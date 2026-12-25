package net.h00k.photoscloud;
import android.content.*;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.util.Size;
import java.io.*;
import java.util.*;
import static android.provider.CloudMediaProviderContract.*;

/** Pont en lecture seule. Accès réservé au sélecteur système via permission de signature. */
public final class PhotoProvider extends CloudMediaProvider {
    private Catalog catalog;
    @Override public boolean onCreate(){catalog=Catalog.get(getContext());return true;}
    private void check(){
        if(Binder.getCallingUid()!=android.os.Process.myUid())
            getContext().enforceCallingPermission(MANAGE_CLOUD_MEDIA_PROVIDERS_PERMISSION,"Sélecteur Android uniquement");
    }
    private Catalog.Snapshot visibleSnapshot(){
        long identity=Binder.clearCallingIdentity();
        try{Catalog.Snapshot s=catalog.snapshot();
            if(!s.tree.isEmpty()&&!catalog.hasGrant(s.tree))
                return new Catalog.Snapshot("","revoked-"+s.id,Collections.emptyList());
            return s;
        }finally{Binder.restoreCallingIdentity(identity);}
    }
    @Override public Bundle onGetMediaCollectionInfo(Bundle extras){
        check();Catalog.Snapshot s=visibleSnapshot();Bundle b=new Bundle();
        b.putString(MediaCollectionInfo.MEDIA_COLLECTION_ID,s.id);
        b.putLong(MediaCollectionInfo.LAST_MEDIA_SYNC_GENERATION,1L);
        b.putString(MediaCollectionInfo.ACCOUNT_NAME,"H00K Photos Cloud");
        return b;
    }
    private Bundle cursorExtras(Catalog.Snapshot s,ArrayList<String> honored){
        Bundle b=new Bundle();b.putString(EXTRA_MEDIA_COLLECTION_ID,s.id);
        // PickerSyncController.validateCursor lit une ArrayList<String>, pas String[].
        b.putStringArrayList(ContentResolver.EXTRA_HONORED_ARGS,honored);return b;
    }
    @Override public Cursor onQueryMedia(Bundle extras){
        check();Catalog.Snapshot s=visibleSnapshot();
        MatrixCursor c=new MatrixCursor(new String[]{MediaColumns.ID,MediaColumns.DATE_TAKEN_MILLIS,
            MediaColumns.SYNC_GENERATION,MediaColumns.MIME_TYPE,MediaColumns.STANDARD_MIME_TYPE_EXTENSION,
            MediaColumns.SIZE_BYTES,MediaColumns.DURATION_MILLIS,MediaColumns.MEDIA_STORE_URI,
            MediaColumns.WIDTH,MediaColumns.HEIGHT,MediaColumns.ORIENTATION,MediaColumns.IS_FAVORITE});
        ArrayList<String> honored=new ArrayList<>();
        long gen=extras==null?-1:extras.getLong(EXTRA_SYNC_GENERATION,-1);
        String album=extras==null?null:extras.getString(EXTRA_ALBUM_ID);
        if(extras!=null&&extras.containsKey(EXTRA_SYNC_GENERATION))honored.add(EXTRA_SYNC_GENERATION);
        if(album!=null)honored.add(EXTRA_ALBUM_ID);
        long identity=Binder.clearCallingIdentity();
        try{if(gen<1&&catalog.hasGrant(s.tree)){
            List<Catalog.Item> photos=s.items;
            if(album!=null){
                Catalog.Album group=s.albumsById.get(album);
                photos=group==null?Collections.emptyList():group.photos;
            }
            for(Catalog.Item i:photos)c.addRow(new Object[]{i.id,i.date,1L,i.mime,0,i.size,0L,null,null,null,null,0});
        }}
        finally{Binder.restoreCallingIdentity(identity);}
        c.setExtras(cursorExtras(s,honored));
        android.util.Log.i("H00KPhotos","media query: album="+(album!=null)+", found="+(album==null||s.albumsById.containsKey(album))+", generation="+gen+", rows="+c.getCount()+", honored="+honored.size());
        return c;
    }
    @Override public Cursor onQueryDeletedMedia(Bundle extras){
        check();Catalog.Snapshot s=visibleSnapshot();
        MatrixCursor c=new MatrixCursor(new String[]{MediaColumns.ID});
        ArrayList<String> honored=new ArrayList<>();
        if(extras!=null&&extras.containsKey(EXTRA_SYNC_GENERATION))honored.add(EXTRA_SYNC_GENERATION);
        c.setExtras(cursorExtras(s,honored));return c;
    }
    @Override public Cursor onQueryAlbums(Bundle extras){
        check();Catalog.Snapshot s=visibleSnapshot();
        MatrixCursor c=new MatrixCursor(new String[]{AlbumColumns.ID,AlbumColumns.DISPLAY_NAME,
          AlbumColumns.DATE_TAKEN_MILLIS,AlbumColumns.MEDIA_COVER_ID,AlbumColumns.MEDIA_COUNT});
        ArrayList<String> honored=new ArrayList<>();
        long gen=extras==null?-1:extras.getLong(EXTRA_SYNC_GENERATION,-1);
        if(extras!=null&&extras.containsKey(EXTRA_SYNC_GENERATION))honored.add(EXTRA_SYNC_GENERATION);
        if(gen<1)for(Catalog.Album a:s.albums)c.addRow(new Object[]{a.id,a.label,a.date(),a.cover(),a.photos.size()});
        c.setExtras(cursorExtras(s,honored));return c;
    }
    @Override public ParcelFileDescriptor onOpenMedia(String mediaId,Bundle extras,CancellationSignal cancel)throws FileNotFoundException{
        check();long identity=Binder.clearCallingIdentity();
        try{Catalog.Item i=catalog.resolve(mediaId);
            if(cancel!=null)cancel.throwIfCanceled();
            ParcelFileDescriptor p=getContext().getContentResolver().openFileDescriptor(Uri.parse(i.uri),"r",cancel);
            if(p==null)throw new FileNotFoundException("Impossible de lire la photo");
            return p;
        }finally{Binder.restoreCallingIdentity(identity);}
    }
    @Override public AssetFileDescriptor onOpenPreview(String mediaId,Point size,Bundle extras,CancellationSignal cancel)throws FileNotFoundException{
        check();long identity=Binder.clearCallingIdentity();
        try{return makePreview(mediaId,size,cancel);}finally{Binder.restoreCallingIdentity(identity);}
    }
    private AssetFileDescriptor makePreview(String mediaId,Point size,CancellationSignal cancel)throws FileNotFoundException{
        Catalog.Item i=catalog.resolve(mediaId);
        if(cancel!=null)cancel.throwIfCanceled();
        Uri uri=Uri.parse(i.uri);ContentResolver r=getContext().getContentResolver();
        int w=Math.max(32,Math.min(1024,size==null?256:size.x)),h=Math.max(32,Math.min(1024,size==null?256:size.y));
        Bitmap bitmap=null;File tmp=null;
        try{
            try{bitmap=r.loadThumbnail(uri,new Size(w,h),cancel);}
            catch(IOException|UnsupportedOperationException ex){
                if(cancel!=null)cancel.throwIfCanceled();
                bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(r,uri),(decoder,info,source)->{
                    Size original=info.getSize();
                    float ratio=Math.min(1f,Math.min((float)w/original.getWidth(),(float)h/original.getHeight()));
                    decoder.setTargetSize(Math.max(1,Math.round(original.getWidth()*ratio)),Math.max(1,Math.round(original.getHeight()*ratio)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
            }
            if(cancel!=null)cancel.throwIfCanceled();
            tmp=File.createTempFile("preview-",".jpg",getContext().getCacheDir());
            try(FileOutputStream out=new FileOutputStream(tmp)){
                if(!bitmap.compress(Bitmap.CompressFormat.JPEG,85,out))throw new IOException("Miniature indisponible");
            }
            ParcelFileDescriptor fd=ParcelFileDescriptor.open(tmp,ParcelFileDescriptor.MODE_READ_ONLY);
            return new AssetFileDescriptor(fd,0,tmp.length());
        }catch(IOException|RuntimeException e){
            if(e instanceof OperationCanceledException)throw (OperationCanceledException)e;
            throw new FileNotFoundException("Miniature indisponible");
        }finally{if(bitmap!=null)bitmap.recycle();if(tmp!=null)tmp.delete();}
    }
}
