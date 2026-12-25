package net.h00k.photoscloud;
import java.util.*;
public class CatalogTest {
    private static void require(boolean value,String label){if(!value)throw new AssertionError(label);}
    public static void main(String[] args)throws Exception{
        String a=Catalog.stableId("content://example/tree/test/document/photo1");
        String b=Catalog.stableId("content://example/tree/test/document/photo2");
        require(a.length()==64,"identifiant SHA256");
        require(!a.equals(b),"identifiants distincts");
        require(a.equals(Catalog.stableId("content://example/tree/test/document/photo1")),"stable");
        require(Catalog.stableId("abc").equals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"),"SHA256 référence");
        Catalog.Item first=new Catalog.Item(a,"one","image/jpeg",100,1000);
        Catalog.Item second=new Catalog.Item(b,"two","image/png",200,2000);
        Catalog.Snapshot snap=new Catalog.Snapshot("test","collection",Arrays.asList(first,second));
        require(snap.items.get(0)==second,"tri plus récent d'abord");
        require(snap.byId.get(a)==first&&snap.items.size()==2,"index");
        boolean immutable=false;try{snap.items.clear();}catch(UnsupportedOperationException e){immutable=true;}
        require(immutable,"instantané immuable");
        require(snap.albums.size()==1,"album principal");
        require(snap.albumsById.get(Catalog.ALL_ALBUM).photos.size()==2,"tout Nextcloud");
        Catalog.Item nested1=new Catalog.Item(a,"one","image/jpeg",100,1000,"folder-a","Voyages / Saint-Martin");
        Catalog.Item nested2=new Catalog.Item(b,"two","image/png",200,2000,"folder-a","Voyages / Saint-Martin");
        Catalog.Item nested3=new Catalog.Item("c","three","image/png",200,3000,"folder-b","Famille / Saint-Martin");
        Catalog.Item root=new Catalog.Item("d","four","image/jpeg",200,4000);
        Catalog.Snapshot grouped=new Catalog.Snapshot("test","v2",Arrays.asList(nested1,nested2,nested3,root));
        require(grouped.albums.size()==3,"album principal + deux dossiers");
        require(grouped.albumsById.get(Catalog.ALL_ALBUM).photos.size()==4,"album complet");
        require(grouped.albumsById.get("folder-a").photos.size()==2,"filtrage dossier A");
        require(grouped.albumsById.get("folder-b").photos.size()==1,"séparation deux chemins de même nom");
        require(grouped.albumsById.get("folder-a").cover().equals(b),"couverture récente");
        require(grouped.albumsById.get("folder-a").label.equals("Nextcloud / Voyages / Saint-Martin"),"chemin hiérarchique");
        require(grouped.items.size()==4,"aucune duplication globale");
        require(new Catalog.Snapshot("","empty",Collections.emptyList()).albums.isEmpty(),"pas d’album vide");
        System.out.println("17 assertions réussies : SHA256, index, tri, regroupement, chemins et couvertures.");
    }
}
