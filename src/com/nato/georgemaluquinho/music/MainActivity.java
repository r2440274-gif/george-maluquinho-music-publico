package com.nato.georgemaluquinho.music;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int PICK_AUDIO=41, REQ_AUDIO=42;
    private static final String[] CATEGORIES={"Funk","Rock","Pop","Inglês"};
    private final int BG=Color.rgb(12,13,19), PANEL=Color.rgb(25,27,37), PANEL2=Color.rgb(35,38,51), WHITE=Color.rgb(247,248,252), MUTED=Color.rgb(166,172,190), ACCENT=Color.rgb(139,92,246), ACCENT2=Color.rgb(46,213,180);
    private LinearLayout root,listBox;
    private Button playButton;
    private TextView status,nowPlaying,timeNow,timeTotal,speedLabel,pitchLabel,filterLabel;
    private ProgressBar progress;
    private SeekBar timeline;
    private ImageView cover;
    private final ArrayList<Track> tracks=new ArrayList<>();
    private MediaPlayer player;
    private int current=-1;
    private float speed=1f,pitch=1f;
    private boolean prepared=false,seeking=false;
    private String activeFilter="Tudo";
    private final Handler handler=new Handler();
    private final Runnable ticker=new Runnable(){@Override public void run(){updatePlaybackTime();if(prepared)handler.postDelayed(this,500);}};

    private static class Track {
        String title,file,artist="",album="",genre="";
        ArrayList<String> categories=new ArrayList<>();
        Track(String t,String f){title=t;file=f;}
    }

    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);if(Build.VERSION.SDK_INT>=29)getWindow().setDecorFitsSystemWindows(true);buildUi();loadTracks();renderTracks();}
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private Button button(String label,boolean primary){Button b=new Button(this);b.setText(label);b.setTextColor(WHITE);b.setTextSize(14);b.setAllCaps(false);b.setPadding(dp(12),0,dp(12),0);b.setBackground(shape(primary?ACCENT:PANEL2,16));return b;}
    private LinearLayout.LayoutParams lp(int w,int h,int l,int t,int r,int b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));p.setMargins(dp(l),dp(t),dp(r),dp(b));return p;}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(20),dp(18),dp(20),dp(26));root.setBackgroundColor(BG);scroll.addView(root);setContentView(scroll);
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);root.addView(heading,lp(-1,52,0,0,0,3));TextView title=text("GEORGE\nMALUQUINHO MUSIC",19,WHITE);title.setTypeface(null,Typeface.BOLD);title.setLineSpacing(-dp(1),1);heading.addView(title,new LinearLayout.LayoutParams(0,dp(50),1));Button menu=button("⋮",false);menu.setTextSize(26);heading.addView(menu,lp(48,48,8,0,0,0));menu.setOnClickListener(v->showMenu(menu));
        root.addView(text("Sua coleção, do seu jeito. Offline e organizada.",14,MUTED),lp(-1,-2,0,0,0,16));
        Button importAll=button("⇩  Importar músicas do aparelho",true);root.addView(importAll,lp(-1,54,0,0,0,9));importAll.setOnClickListener(v->requestLibraryPermission());
        Button choose=button("＋  Escolher arquivos manualmente",false);root.addView(choose,lp(-1,48,0,0,0,13));choose.setOnClickListener(v->pickFiles());
        status=text("Importar músicas copia arquivos para o espaço privado do app; os originais nunca são alterados.",13,MUTED);status.setLineSpacing(dp(2),1);root.addView(status,lp(-1,-2,0,0,0,7));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT2));progress.setVisibility(View.GONE);root.addView(progress,lp(-1,6,0,0,0,15));
        LinearLayout libraryHead=new LinearLayout(this);libraryHead.setGravity(Gravity.CENTER_VERTICAL);root.addView(libraryHead,lp(-1,32,0,2,0,7));TextView lib=text("SUA BIBLIOTECA",12,MUTED);lib.setTypeface(null,Typeface.BOLD);libraryHead.addView(lib,new LinearLayout.LayoutParams(0,dp(32),1));filterLabel=text("Tudo ▾",13,WHITE);filterLabel.setPadding(dp(10),0,dp(10),0);filterLabel.setBackground(shape(PANEL2,14));libraryHead.addView(filterLabel,lp(-2,32,0,0,0,0));filterLabel.setOnClickListener(v->showCategories());
        listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);root.addView(listBox,lp(-1,-2,0,0,0,17));
        LinearLayout playerBox=new LinearLayout(this);playerBox.setOrientation(LinearLayout.VERTICAL);playerBox.setPadding(dp(16),dp(16),dp(16),dp(16));playerBox.setBackground(shape(PANEL,22));root.addView(playerBox,lp(-1,-2,0,0,0,16));
        TextView now=text("TOCANDO AGORA",11,ACCENT2);now.setTypeface(null,Typeface.BOLD);playerBox.addView(now,lp(-1,22,0,0,0,9));
        LinearLayout trackInfo=new LinearLayout(this);trackInfo.setGravity(Gravity.CENTER_VERTICAL);playerBox.addView(trackInfo,lp(-1,112,0,0,0,12));cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackground(shape(PANEL2,17));cover.setImageResource(android.R.drawable.ic_media_play);trackInfo.addView(cover,lp(104,104,0,0,14,0));LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);trackInfo.addView(info,new LinearLayout.LayoutParams(0,-1,1));nowPlaying=text("Nenhuma faixa selecionada",16,WHITE);nowPlaying.setTypeface(null,Typeface.BOLD);nowPlaying.setMaxLines(2);info.addView(nowPlaying,lp(-1,-2,0,0,0,5));info.addView(text("Toque numa música para começar",12,MUTED),lp(-1,-2,0,0,0,0));
        timeline=new SeekBar(this);timeline.setMax(1000);timeline.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));timeline.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));playerBox.addView(timeline,lp(-1,34,0,0,0,0));timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean user){if(user&&prepared&&player!=null){int d=player.getDuration();timeNow.setText(clock(d*v/1000));}}public void onStartTrackingTouch(SeekBar b){seeking=true;}public void onStopTrackingTouch(SeekBar b){if(prepared&&player!=null)player.seekTo(player.getDuration()*b.getProgress()/1000);seeking=false;}});
        LinearLayout times=new LinearLayout(this);playerBox.addView(times,lp(-1,20,0,-5,0,5));timeNow=text("0:00",12,MUTED);timeTotal=text("0:00",12,MUTED);times.addView(timeNow,new LinearLayout.LayoutParams(0,dp(20),1));timeTotal.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);times.addView(timeTotal,new LinearLayout.LayoutParams(0,dp(20),1));
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);playerBox.addView(controls,lp(-1,54,0,0,0,8));Button prev=button("⏮",false);playButton=button("▶",true);Button next=button("⏭",false);controls.addView(prev,lp(60,48,5,0,5,0));controls.addView(playButton,lp(120,52,8,0,8,0));controls.addView(next,lp(60,48,5,0,5,0));prev.setOnClickListener(v->playIndex(current<=0?Math.max(0,tracks.size()-1):current-1));next.setOnClickListener(v->playIndex(tracks.isEmpty()?0:(current+1)%tracks.size()));playButton.setOnClickListener(v->{if(player!=null&&prepared){if(player.isPlaying()){player.pause();playButton.setText("▶");}else{player.start();playButton.setText("❚❚");handler.removeCallbacks(ticker);handler.post(ticker);}}else if(!tracks.isEmpty())playIndex(current<0?0:current);});
        speedLabel=text("Velocidade 100%",13,WHITE);playerBox.addView(speedLabel,lp(-1,24,0,8,0,1));SeekBar sp=seekbar();playerBox.addView(sp,lp(-1,32,0,0,0,4));sp.setProgress(50);sp.setOnSeekBarChangeListener(paramListener(true));pitchLabel=text("Tom 100%",13,WHITE);playerBox.addView(pitchLabel,lp(-1,24,0,3,0,0));SeekBar pi=seekbar();playerBox.addView(pi,lp(-1,32,0,0,0,0));pi.setProgress(50);pi.setOnSeekBarChangeListener(paramListener(false));
        TextView safety=text("As cópias ficam no app; confirme que cada uma toca antes de remover qualquer original. Não apagamos originais. A desinstalação remove as cópias privadas.",12,MUTED);safety.setLineSpacing(dp(2),1);root.addView(safety,lp(-1,-2,0,0,0,0));
    }
    private SeekBar seekbar(){SeekBar s=new SeekBar(this);s.setMax(150);s.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));s.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE));return s;}
    private SeekBar.OnSeekBarChangeListener paramListener(final boolean isSpeed){return new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int value,boolean user){float x=(50+value)/100f;if(isSpeed){speed=x;speedLabel.setText("Velocidade "+Math.round(x*100)+"%");}else{pitch=x;pitchLabel.setText("Tom "+Math.round(x*100)+"%");}applyParams();}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}};}
    private void showMenu(View anchor){PopupMenu p=new PopupMenu(this,anchor);p.getMenu().add("Categorias");p.getMenu().add("Importar músicas do aparelho");p.getMenu().add("Escolher arquivos manualmente");p.setOnMenuItemClickListener(item->{String s=item.getTitle().toString();if(s.equals("Categorias"))showCategories();else if(s.startsWith("Importar"))requestLibraryPermission();else pickFiles();return true;});p.show();}
    private void showCategories(){String[] opts={"Tudo","Funk","Rock","Pop","Inglês"};new AlertDialog.Builder(this).setTitle("Filtrar por categoria").setItems(opts,(d,which)->{activeFilter=opts[which];filterLabel.setText(activeFilter+" ▾");renderTracks();}).setNeutralButton("Como funciona?",(d,w)->new AlertDialog.Builder(this).setTitle("Categorias da sua biblioteca").setMessage("Uma música pode ter mais de uma categoria. Toque e segure uma faixa para editar. Funk, Rock e Pop só são sugeridos automaticamente quando o gênero do arquivo informa isso. Inglês é uma categoria manual: o app não tenta adivinhar o idioma pela música.").setPositiveButton("Entendi",null).show()).setNegativeButton("Fechar",null).show();}
    private void editCategories(int index){Track t=tracks.get(index);boolean[] checked=new boolean[CATEGORIES.length];for(int i=0;i<CATEGORIES.length;i++)checked[i]=t.categories.contains(CATEGORIES[i]);new AlertDialog.Builder(this).setTitle("Categorias · "+t.title).setMultiChoiceItems(CATEGORIES,checked,(d,which,on)->{if(on&&!t.categories.contains(CATEGORIES[which]))t.categories.add(CATEGORIES[which]);if(!on)t.categories.remove(CATEGORIES[which]);}).setPositiveButton("Salvar",(d,w)->{saveTracks();renderTracks();}).setNegativeButton("Cancelar",(d,w)->{loadTracks();renderTracks();}).show();}
    private void requestLibraryPermission(){String permission=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":Manifest.permission.READ_EXTERNAL_STORAGE;if(Build.VERSION.SDK_INT<23||checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED){importDeviceLibrary();return;}requestPermissions(new String[]{permission},REQ_AUDIO);}
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){super.onRequestPermissionsResult(requestCode,permissions,results);if(requestCode==REQ_AUDIO){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)importDeviceLibrary();else status.setText("Sem permissão, nada foi importado. Você ainda pode escolher arquivos manualmente.");}}
    private void importDeviceLibrary(){ArrayList<Uri> uris=new ArrayList<>();String[] cols={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.DISPLAY_NAME};try(Cursor c=getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,cols,MediaStore.Audio.Media.IS_MUSIC+" != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")){if(c!=null){int id=c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);while(c.moveToNext())uris.add(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,c.getLong(id)));}}catch(Exception e){status.setText("Não foi possível ler a biblioteca de áudio deste aparelho.");return;}if(uris.isEmpty()){status.setText("Nenhuma faixa de música acessível foi encontrada. Você pode escolher arquivos manualmente.");return;}copyUris(uris);}
    private void pickFiles(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK_AUDIO);}
    @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=PICK_AUDIO||res!=RESULT_OK||data==null)return;ArrayList<Uri> us=new ArrayList<>();if(data.getClipData()!=null){for(int n=0;n<data.getClipData().getItemCount();n++)us.add(data.getClipData().getItemAt(n).getUri());}else if(data.getData()!=null)us.add(data.getData());if(!us.isEmpty())copyUris(us);}
    private void copyUris(ArrayList<Uri> uris){progress.setVisibility(View.VISIBLE);progress.setIndeterminate(true);status.setText("Preparando importação…");new Thread(()->{int ok=0,dup=0,fail=0;long done=0;for(int i=0;i<uris.size();i++){Uri uri=uris.get(i);String name=queryName(uri);final int index=i+1,total=uris.size();runOnUiThread(()->status.setText("Importando "+index+" de "+total+": "+name));File tmp=new File(songDir(),".import-"+System.nanoTime()+".tmp");try{MessageDigest digest=MessageDigest.getInstance("SHA-256");try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(tmp)){if(in==null)throw new Exception("Fonte indisponível");byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);digest.update(buf,0,n);}out.getFD().sync();}String hash=hex(digest.digest());if(hasHash(hash,tmp)){tmp.delete();dup++;continue;}Track t=readMetadata(tmp,name);String filename=java.util.UUID.randomUUID().toString()+fileExtension(name);File dest=new File(songDir(),filename);if(!tmp.renameTo(dest))throw new Exception("Falha ao concluir cópia");t.file=filename;synchronized(tracks){tracks.add(t);saveTracks();}ok++;done+=dest.length();}catch(Exception e){tmp.delete();fail++;}}final int copied=ok,duplicates=dup,failed=fail;runOnUiThread(()->{progress.setVisibility(View.GONE);progress.setIndeterminate(false);status.setText("Concluído: "+copied+" nova(s), "+duplicates+" duplicada(s) ignorada(s), "+failed+" falha(s). Cópias armazenadas no app.");renderTracks();});}).start();}
    private String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x));return s.toString();}
    private boolean hasHash(String hash,File candidate){synchronized(tracks){for(Track t:tracks){File f=new File(songDir(),t.file);if(!f.exists()||f.length()!=candidate.length())continue;try{MessageDigest d=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}if(hash.equals(hex(d.digest())))return true;}catch(Exception ignored){}}}return false;}
    private Track readMetadata(File f,String fallback){Track t=new Track(fallback,f.getName());MediaMetadataRetriever r=new MediaMetadataRetriever();try{r.setDataSource(f.getAbsolutePath());String title=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);String artist=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);String album=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM);String genre=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE);if(title!=null&&!title.trim().isEmpty())t.title=title.trim();if(artist!=null)t.artist=artist;if(album!=null)t.album=album;if(genre!=null){t.genre=genre;String g=genre.trim().toLowerCase(Locale.ROOT);if(g.equals("funk")||g.equals("rock")||g.equals("pop")){String cat=g.substring(0,1).toUpperCase(Locale.ROOT)+g.substring(1);t.categories.add(cat);}}}catch(Exception ignored){}finally{try{r.release();}catch(Exception ignored){}}return t;}
    private String queryName(Uri uri){String n=null;try(Cursor c=getContentResolver().query(uri,null,null,null,null)){if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)n=c.getString(i);}}catch(Exception ignored){}return n==null||n.trim().isEmpty()?"Áudio":n;}
    private String fileExtension(String n){int d=n.lastIndexOf('.');if(d<0||d==n.length()-1)return ".audio";String e=n.substring(d+1).toLowerCase(Locale.ROOT);return e.matches("[a-z0-9]{1,8}")?"."+e:".audio";}
    private File songDir(){File d=new File(getFilesDir(),"songs");if(!d.exists())d.mkdirs();return d;}
    private void saveTracks(){try{JSONArray a=new JSONArray();for(Track t:tracks){JSONObject o=new JSONObject();o.put("title",t.title);o.put("file",t.file);o.put("artist",t.artist);o.put("album",t.album);o.put("genre",t.genre);JSONArray c=new JSONArray();for(String x:t.categories)c.put(x);o.put("categories",c);a.put(o);}getSharedPreferences("library",0).edit().putString("tracks",a.toString()).apply();}catch(Exception ignored){}}
    private void loadTracks(){tracks.clear();try{JSONArray a=new JSONArray(getSharedPreferences("library",0).getString("tracks","[]"));for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);Track t=new Track(o.getString("title"),o.getString("file"));t.artist=o.optString("artist","");t.album=o.optString("album","");t.genre=o.optString("genre","");JSONArray c=o.optJSONArray("categories");if(c!=null)for(int j=0;j<c.length();j++){String x=c.optString(j);if(Arrays.asList(CATEGORIES).contains(x))t.categories.add(x);}if(new File(songDir(),t.file).exists())tracks.add(t);}}catch(Exception ignored){}}
    private void renderTracks(){if(listBox==null)return;listBox.removeAllViews();int visible=0;for(int i=0;i<tracks.size();i++){final int ix=i;Track t=tracks.get(i);if(!activeFilter.equals("Tudo")&&!t.categories.contains(activeFilter))continue;visible++;LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(dp(14),dp(10),dp(10),dp(10));row.setBackground(shape(PANEL,17));listBox.addView(row,lp(-1,-2,0,0,0,8));LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);row.addView(top,lp(-1,-2,0,0,0,3));TextView icon=text("♫",19,ACCENT2);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(PANEL2,12));top.addView(icon,lp(42,42,0,0,11,0));LinearLayout tx=new LinearLayout(this);tx.setOrientation(LinearLayout.VERTICAL);top.addView(tx,new LinearLayout.LayoutParams(0,-2,1));TextView title=text(t.title,15,WHITE);title.setTypeface(null,Typeface.BOLD);title.setMaxLines(1);tx.addView(title,lp(-1,-2,0,0,0,2));String meta=t.artist.isEmpty()?"Áudio offline":t.artist+(t.album.isEmpty()?"":" · "+t.album);TextView sub=text(meta,12,MUTED);sub.setMaxLines(1);tx.addView(sub,lp(-1,-2,0,0,0,0));TextView more=text("⋮",24,MUTED);more.setGravity(Gravity.CENTER);top.addView(more,lp(34,42,5,0,0,0));more.setOnClickListener(v->editCategories(ix));row.setOnClickListener(v->playIndex(ix));row.setOnLongClickListener(v->{editCategories(ix);return true;});if(!t.categories.isEmpty()){TextView tags=text(android.text.TextUtils.join("  ·  ",t.categories),11,ACCENT2);row.addView(tags,lp(-1,-2,53,5,0,0));}}
        if(visible==0){TextView empty=text(tracks.isEmpty()?"Ainda não há músicas salvas. Importe do aparelho ou escolha arquivos.":"Nenhuma música nesta categoria. Segure uma faixa para editar categorias.",14,MUTED);empty.setPadding(dp(10),dp(16),dp(10),dp(16));listBox.addView(empty);} }
    private void playIndex(int index){if(index<0||index>=tracks.size())return;releasePlayer();current=index;Track t=tracks.get(index);nowPlaying.setText(t.title);status.setText(t.artist.isEmpty()?"Reproduzindo cópia offline":"♫  "+t.artist);cover.setImageResource(android.R.drawable.ic_media_play);timeline.setProgress(0);timeNow.setText("0:00");timeTotal.setText("0:00");try{MediaMetadataRetriever r=new MediaMetadataRetriever();r.setDataSource(new File(songDir(),t.file).getAbsolutePath());byte[] art=r.getEmbeddedPicture();if(art!=null)cover.setImageBitmap(BitmapFactory.decodeByteArray(art,0,art.length));r.release();}catch(Exception ignored){}player=new MediaPlayer();try{player.setDataSource(new File(songDir(),t.file).getAbsolutePath());player.setOnPreparedListener(mp->{prepared=true;applyParams();mp.start();if(playButton!=null)playButton.setText("❚❚");timeTotal.setText(clock(mp.getDuration()));handler.removeCallbacks(ticker);handler.post(ticker);status.setText("Reproduzindo cópia offline");});player.setOnCompletionListener(mp->{if(!tracks.isEmpty())playIndex((current+1)%tracks.size());});player.setOnErrorListener((mp,w,e)->{status.setText("Não foi possível reproduzir este formato ou arquivo.");prepared=false;if(playButton!=null)playButton.setText("▶");return true;});player.prepareAsync();}catch(Exception e){status.setText("Erro ao abrir a faixa salva.");releasePlayer();}}
    private String clock(int ms){int sec=Math.max(0,ms/1000);return (sec/60)+":"+String.format(Locale.ROOT,"%02d",sec%60);}
    private void updatePlaybackTime(){if(player==null||!prepared)return;try{int dur=player.getDuration(),pos=player.getCurrentPosition();if(!seeking&&dur>0)timeline.setProgress((int)(pos*1000L/dur));timeNow.setText(clock(pos));timeTotal.setText(clock(dur));}catch(Exception ignored){}}
    private void applyParams(){if(player!=null&&prepared){try{PlaybackParams p=new PlaybackParams();p.setSpeed(speed);p.setPitch(pitch);player.setPlaybackParams(p);}catch(Exception e){status.setText("O aparelho não aplicou o ajuste de tom/velocidade.");}}}
    private void releasePlayer(){handler.removeCallbacks(ticker);if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}prepared=false;}
    @Override protected void onDestroy(){releasePlayer();super.onDestroy();}
}
