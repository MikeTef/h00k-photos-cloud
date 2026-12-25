package net.h00k.photoscloud;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.AtomicFile;
import java.io.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Catalogue privé de métadonnées. Aucun original n'est téléchargé pendant l'indexation. */
final class Catalog {
    static final String AUTHORITY="net.h00k.photoscloud.media";
    static final int MAX_IMAGES=15000, MAX_DOCUMENTS=50000;
    static final String ALL_ALBUM="nextcloud-all";
    static final String[] PROJECTION={
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME
    };
    static final class Item {
        final String id, uri, mime, folderId, folderPath;
        final long size,date;
        Item(String id,String uri,String mime,long size,long date){
            this(id,uri,mime,size,date,ALL_ALBUM,"");
        }
        Item(String id,String uri,String mime,long size,long date,String folderId,String folderPath){
            this.id=id;this.uri=uri;this.mime=mime;this.size=size;this.date=date;this.folderId=folderId;this.folderPath=folderPath;
        }
        JSONObject json() throws JSONException {
            return new JSONObject().put("id",id).put("uri",uri).put("mime",mime)
                .put("size",size).put("date",date).put("folderId",folderId).put("folderPath",folderPath);
        }
        static Item read(JSONObject o) throws JSONException {
            return new Item(o.getString("id"),o.getString("uri"),o.getString("mime"),o.getLong("size"),o.getLong("date"),o.optString("folderId",ALL_ALBUM),o.optString("folderPath",""));
        }
    }
    static final class Album {
        final String id,label;
        final List<Item> photos;
        Album(String id,String label,List<Item> photos){
            this.id=id;this.label=label;this.photos=Collections.unmodifiableList(photos);
        }
        long date(){return photos.get(0).date;}
        String cover(){return photos.get(0).id;}
    }
    static final class Folder {
        final String id,albumId,path;
        Folder(String id,String albumId,String path){this.id=id;this.albumId=albumId;this.path=path;}
    }
    static final class Snapshot {
        final String tree,id;
        final List<Item> items;
        final Map<String,Item> byId;
        final List<Album> albums;
        final Map<String,Album> albumsById;
        Snapshot(String tree,String id,List<Item> items){
            this.tree=tree;this.id=id;
            ArrayList<Item> ordered=new ArrayList<>(items);
            ordered.sort((a,b)->{int cmp=Long.compare(b.date,a.date);return cmp!=0?cmp:a.id.compareTo(b.id);});
            this.items=Collections.unmodifiableList(ordered);
            HashMap<String,Item> m=new HashMap<>();
            for(Item i:ordered)m.put(i.id,i);
            this.byId=Collections.unmodifiableMap(m);
            // Android expose une liste d'albums plate. Les chemins relatifs
            // conservent les noms de l'arbre sans recopier les photos.
            ArrayList<Album> groups=new ArrayList<>();
            Map<String,List<Item>> folderItems=new LinkedHashMap<>();
            Map<String,String> labels=new HashMap<>();
            for(Item i:ordered)if(!ALL_ALBUM.equals(i.folderId)) {
                folderItems.computeIfAbsent(i.folderId,k->new ArrayList<>()).add(i);
                labels.put(i.folderId,i.folderPath);
            }
            if(!ordered.isEmpty())groups.add(new Album(ALL_ALBUM,"Nextcloud",ordered));
            for(Map.Entry<String,List<Item>> entry:folderItems.entrySet()){
                groups.add(new Album(entry.getKey(),"Nextcloud / "+labels.get(entry.getKey()),entry.getValue()));
            }
            groups.sort((a,b)->{
                if(a.id.equals(b.id))return 0;
                if(ALL_ALBUM.equals(a.id))return -1;
                if(ALL_ALBUM.equals(b.id))return 1;
                int cmp=Long.compare(b.date(),a.date());return cmp==0?a.label.compareTo(b.label):cmp;
            });
            albums=Collections.unmodifiableList(groups);
            HashMap<String,Album> lookup=new HashMap<>();for(Album a:groups)lookup.put(a.id,a);
            albumsById=Collections.unmodifiableMap(lookup);
        }
    }
    private static Catalog instance;
    static synchronized Catalog get(Context c){if(instance==null)instance=new Catalog(c.getApplicationContext());return instance;}
    final Context ctx;
    final AtomicFile file;
    private volatile Snapshot state;
    private Catalog(Context c){
        ctx=c;file=new AtomicFile(new File(c.getFilesDir(),"catalog.json"));
        state=new Snapshot("",UUID.randomUUID().toString(),Collections.emptyList());
        try{
            JSONObject o=new JSONObject(new String(file.readFully(),StandardCharsets.UTF_8));
            String tree=o.getString("tree");
            if(tree.isEmpty()||hasGrant(tree)){
                ArrayList<Item> list=new ArrayList<>();
                JSONArray arr=o.getJSONArray("items");
                if(arr.length()>MAX_IMAGES)throw new IOException("Catalogue trop grand");
                for(int i=0;i<arr.length();i++)list.add(Item.read(arr.getJSONObject(i)));
                state=new Snapshot(tree,o.optInt("schema",1)<3?"v3-"+o.getString("id"):o.getString("id"),list);
            }
        }catch(Exception ignored){}
    }
    Snapshot snapshot(){return state;}
    boolean hasGrant(String tree){
        if(tree.isEmpty())return false;
        for(UriPermission p:ctx.getContentResolver().getPersistedUriPermissions())
            if(p.isReadPermission()&&p.getUri().toString().equals(tree))return true;
        return false;
    }
    private void save(Snapshot s)throws Exception{
        JSONArray a=new JSONArray();for(Item i:s.items)a.put(i.json());
        byte[] raw=new JSONObject().put("schema",3).put("tree",s.tree).put("id",s.id).put("items",a).toString().getBytes(StandardCharsets.UTF_8);
        FileOutputStream out=null;
        try{out=file.startWrite();out.write(raw);file.finishWrite(out);}catch(Exception e){if(out!=null)file.failWrite(out);throw e;}
        state=s;
    }
    private void notifyPicker(Snapshot s){
        try{MediaStore.notifyCloudMediaChangedEvent(ctx.getContentResolver(),AUTHORITY,s.id);}catch(RuntimeException ignored){}
    }
    synchronized void choose(Uri tree)throws Exception{
        String old=state.tree, next=tree.toString();
        if(!hasGrant(next))throw new SecurityException("Autorisation de lecture non conservée");
        if(old.equals(next))return;
        Snapshot s=new Snapshot(next,UUID.randomUUID().toString(),Collections.emptyList());
        save(s);release(old);notifyPicker(s);
    }
    synchronized void disconnect()throws Exception{
        String old=state.tree;
        Snapshot s=new Snapshot("",UUID.randomUUID().toString(),Collections.emptyList());
        save(s);release(old);notifyPicker(s);
    }
    private void release(String old){
        if(!old.isEmpty())try{ctx.getContentResolver().releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(RuntimeException ignored){}
    }
    static String stableId(String uri)throws Exception{
        byte[] b=MessageDigest.getInstance("SHA-256").digest(uri.getBytes(StandardCharsets.UTF_8));
        char[] hex="0123456789abcdef".toCharArray(), result=new char[b.length*2];
        for(int j=0;j<b.length;j++){int n=b[j]&255;result[j*2]=hex[n>>>4];result[j*2+1]=hex[n&15];}return new String(result);
    }
    /** Scan de métadonnées uniquement, effectué hors du thread d'interface. */
    int refresh()throws Exception{
        Snapshot old=state;
        if(!hasGrant(old.tree))throw new SecurityException("Choisis un dossier accessible");
        Uri tree=Uri.parse(old.tree);
        String root=DocumentsContract.getTreeDocumentId(tree);
        Deque<Folder> waiting=new ArrayDeque<>();waiting.add(new Folder(root,ALL_ALBUM,""));
        Set<String> visited=new HashSet<>();
        Map<String,Item> images=new HashMap<>();
        int count=0;
        while(!waiting.isEmpty()){
            if(!state.tree.equals(old.tree))throw new IOException("Dossier modifié");
            Folder folder=waiting.removeFirst();
            String dir=folder.id;
            if(!visited.add(dir))continue;
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,dir);
            try(Cursor c=ctx.getContentResolver().query(children,PROJECTION,null,null,null)){
                if(c==null)throw new IOException("Le fournisseur ne répond pas");
                while(c.moveToNext()){
                    if(++count>MAX_DOCUMENTS)throw new IOException("Dossier trop grand pour cette version. Choisis un sous-dossier.");
                    String doc=c.getString(0),mime=c.getString(1);
                    if(doc==null||mime==null)continue;
                    if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){
                        String name=c.isNull(4)?"Dossier":c.getString(4);
                        if(name==null||name.trim().isEmpty())name="Dossier";
                        String path=folder.path.isEmpty()?name:folder.path+" / "+name;
                        waiting.addLast(new Folder(doc,"folder-"+stableId(DocumentsContract.buildDocumentUriUsingTree(tree,doc).toString()),path));
                        continue;
                    }
                    // V0.1 : photos seulement. Les formats inconnus ou sans taille sont ignorés.
                    if(!mime.startsWith("image/")||c.isNull(2)||c.getLong(2)<=0)continue;
                    String uri=DocumentsContract.buildDocumentUriUsingTree(tree,doc).toString();
                    String id=stableId(uri);
                    images.put(id,new Item(id,uri,mime,c.getLong(2),Math.max(1,c.getLong(3)),folder.albumId,folder.path));
                    if(images.size()>MAX_IMAGES)throw new IOException("Plus de 15 000 photos. Choisis un sous-dossier.");
                }
            }
        }
        synchronized(this){
            if(state!=old||!hasGrant(old.tree))throw new IOException("Dossier ou accès modifié");
            boolean changed=old.items.size()!=images.size();
            if(!changed)for(Item i:old.items){
                Item n=images.get(i.id);
                if(n==null||n.size!=i.size||n.date!=i.date||!n.mime.equals(i.mime)||!n.folderId.equals(i.folderId)||!n.folderPath.equals(i.folderPath)){changed=true;break;}
            }
            if(changed){
                // Une collection nouvelle entraîne une resynchronisation complète, y compris les suppressions.
                Snapshot s=new Snapshot(old.tree,UUID.randomUUID().toString(),new ArrayList<>(images.values()));
                save(s);notifyPicker(s);
            } else notifyPicker(old);
            return images.size();
        }
    }
    Item resolve(String mediaId)throws FileNotFoundException{
        Snapshot s=state;
        Item i=s.byId.get(mediaId);
        if(i==null||!hasGrant(s.tree))throw new FileNotFoundException("Photo indisponible");
        return i;
    }
}
