package net.h00k.photoscloud;
import android.app.Activity;
import android.os.Bundle;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;
public final class SetupActivity extends Activity {
    private static final int CHOOSE=1,TEST=2;
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    private Catalog catalog;
    private TextView status,details;
    private Button choose,refresh,disconnect,test;
    private boolean busy;
    private String note="";
    @Override public void onCreate(Bundle b){
        super.onCreate(b);catalog=Catalog.get(this);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(13,25,43));
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(24),dp(32),dp(24),dp(24));scroll.addView(root);
        TextView title=new TextView(this);title.setText("H00K\nPhotos Cloud");title.setTextSize(32);title.setTextColor(Color.WHITE);title.setTypeface(null,1);root.addView(title);
        TextView intro=new TextView(this);intro.setText("Tes photos Nextcloud dans le sélecteur Android.\nLecture seule • aucun compte supplémentaire");intro.setTextSize(16);intro.setTextColor(0xffa6c4e7);root.addView(intro);
        status=new TextView(this);status.setTextSize(20);status.setTextColor(0xff87c5ff);status.setPadding(0,dp(22),0,dp(8));root.addView(status);
        details=new TextView(this);details.setTextColor(Color.WHITE);details.setTextSize(14);details.setPadding(0,0,0,dp(15));root.addView(details);
        choose=button(root,"Choisir un dossier",v->pick());
        refresh=button(root,"Actualiser le catalogue",v->scan());
        test=button(root,"Tester le sélecteur de photos",v->{
            try{Intent i=new Intent(MediaStore.ACTION_PICK_IMAGES);i.setType("image/*");startActivityForResult(i,TEST);}catch(RuntimeException ex){note="Sélecteur indisponible";update();}
        });
        disconnect=button(root,"Retirer l'accès au dossier",v->new android.app.AlertDialog.Builder(this).setTitle("Retirer l'accès ?").setMessage("Les photos originales ne sont pas modifiées. Seul le catalogue local et l'autorisation de lecture seront retirés.").setNegativeButton("Annuler",null).setPositiveButton("Retirer",(d,w)->{
            try{catalog.disconnect();note="Accès retiré";}catch(Exception e){note="Impossible de retirer l'accès";}update();
        }).show());
        TextView info=new TextView(this);info.setTextColor(0xffa6c4e7);info.setTextSize(13);info.setPadding(0,dp(20),0,0);
        info.setText("V0.3 • Android 13 ou supérieur\nChoisis d'abord un petit dossier dans Nextcloud, puis actualise. Le fournisseur doit être autorisé sur Android avant d'apparaître dans la liste des sources cloud. Les dossiers apparaissent comme albums virtuels. Les photos sont chargées à la demande. Limite de test : 15 000 photos.");root.addView(info);
        setContentView(scroll);update();
    }
    @Override protected void onResume(){super.onResume();if(status!=null)update();}
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private Button button(LinearLayout root,String text,View.OnClickListener click){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(16);b.setOnClickListener(click);root.addView(b,new LinearLayout.LayoutParams(-1,dp(57)));return b;
    }
    private void update(){
        Catalog.Snapshot s=catalog.snapshot();
        boolean grant=catalog.hasGrant(s.tree);
        boolean active=false;
        try{active=MediaStore.isCurrentCloudMediaProviderAuthority(getContentResolver(),Catalog.AUTHORITY);}catch(RuntimeException ignored){}
        status.setText((grant?s.items.size()+" photos • "+s.albums.size()+" albums":"Aucun dossier sélectionné")+"\n"+(active?"Source cloud active":"Source cloud non active"));
        details.setText(busy?"Indexation en cours…":note);
        choose.setEnabled(!busy);refresh.setEnabled(!busy&&grant);disconnect.setEnabled(!busy&&grant);test.setEnabled(!busy);
    }
    private void pick(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,CHOOSE);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        if(request==CHOOSE){
            try{
                if((data.getFlags()&Intent.FLAG_GRANT_READ_URI_PERMISSION)==0)throw new SecurityException();
                getContentResolver().takePersistableUriPermission(data.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);
                catalog.choose(data.getData());note="Dossier choisi";scan();
            }catch(Exception e){note="Impossible de conserver l'accès en lecture. Essaie un autre dossier.";update();}
        }else if(request==TEST){
            note="Une photo a été sélectionnée par Android. Aucun fichier copié par ce test.";update();
        }
    }
    private void scan(){
        if(busy)return;busy=true;update();
        WORK.execute(()->{
            String result;
            try{int n=catalog.refresh();result=n+" photos disponibles. Réouvre le sélecteur pour vérifier.";}
            catch(Exception e){result="Indexation impossible : "+(e.getMessage()==null?"source indisponible":e.getMessage());}
            final String message=result;
            runOnUiThread(()->{if(!isDestroyed()){busy=false;note=message;update();}});
        });
    }
}
