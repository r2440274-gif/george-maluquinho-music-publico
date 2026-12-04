package com.nato.georgemaluquinho.music;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int PICK_AUDIO = 41;
    private final int BG = Color.rgb(8,8,10), PANEL = Color.rgb(24,24,28), WHITE = Color.WHITE, MUTED = Color.rgb(175,175,185), ACCENT = Color.rgb(210,45,75);
    private LinearLayout root, listBox;
    private TextView status, nowPlaying, speedLabel, pitchLabel;
    private ProgressBar progress;
    private ArrayList<Track> tracks = new ArrayList<>();
    private MediaPlayer player;
    private int current = -1;
    private float speed = 1f, pitch = 1f;
    private boolean prepared = false;

    private static class Track {
        String title, file;
        Track(String t, String f) { title=t; file=f; }
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.BLACK); getWindow().setNavigationBarColor(Color.BLACK);
        buildUi(); loadTracks(); renderTracks();
    }

    private TextView text(String s, int size, int color) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); v.setGravity(Gravity.CENTER_VERTICAL); return v;
    }
    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(WHITE); b.setAllCaps(false); b.setBackground(rounded(ACCENT, 18)); return b;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(20,18,20,24); root.setBackgroundColor(BG); scroll.addView(root);
        setContentView(scroll);
        TextView title = text("🎧  George Maluquinho Music", 24, WHITE); title.setTypeface(null, Typeface.BOLD); root.addView(title, lp(-1,-2,0,0,0,8));
        root.addView(text("Sua música, salva para ouvir offline", 14, MUTED), lp(-1,-2,0,0,0,18));
        Button add = button("＋  Escolher músicas"); add.setOnClickListener(v -> pickFiles()); root.addView(add, lp(-1,54,0,0,0,14));
        status = text("", 13, MUTED); root.addView(status, lp(-1,-2,0,0,0,3));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setMax(100); progress.setVisibility(View.GONE); root.addView(progress,lp(-1,8,0,0,0,12));
        TextView library = text("MINHA BIBLIOTECA", 13, MUTED); library.setTypeface(null,Typeface.BOLD); root.addView(library,lp(-1,-2,0,0,0,8));
        listBox = new LinearLayout(this); listBox.setOrientation(LinearLayout.VERTICAL); root.addView(listBox,lp(-1,-2,0,0,0,15));
        LinearLayout playerBox = new LinearLayout(this); playerBox.setOrientation(LinearLayout.VERTICAL); playerBox.setPadding(14,13,14,14); playerBox.setBackground(rounded(PANEL,20)); root.addView(playerBox,lp(-1,-2,0,0,0,12));
        nowPlaying = text("Nenhuma faixa selecionada", 16, WHITE); nowPlaying.setTypeface(null,Typeface.BOLD); playerBox.addView(nowPlaying,lp(-1,-2,0,0,0,12));
        LinearLayout controls = new LinearLayout(this); controls.setGravity(Gravity.CENTER); playerBox.addView(controls,lp(-1,52,0,0,0,14));
        Button prev=button("⏮"); Button play=button("▶  Tocar / pausar"); Button next=button("⏭");
        controls.addView(prev,new LinearLayout.LayoutParams(58,50)); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,50,1); p.setMargins(9,0,9,0); controls.addView(play,p); controls.addView(next,new LinearLayout.LayoutParams(58,50));
        prev.setOnClickListener(v -> playIndex(Math.max(0,current-1))); next.setOnClickListener(v -> playIndex(Math.min(tracks.size()-1,current+1)));
        play.setOnClickListener(v -> { if (player!=null && prepared) { if(player.isPlaying()) { player.pause(); play.setText("▶  Retomar"); } else { player.start(); play.setText("❚❚  Pausar"); } } else if(!tracks.isEmpty()) playIndex(current<0?0:current); });
        speedLabel=text("Velocidade: 100%",14,WHITE); playerBox.addView(speedLabel,lp(-1,-2,0,0,0,3)); SeekBar sp=seekbar(); playerBox.addView(sp,lp(-1,38,0,0,0,6)); sp.setProgress(50); sp.setOnSeekBarChangeListener(listener(true));
        pitchLabel=text("Tom: 100%",14,WHITE); playerBox.addView(pitchLabel,lp(-1,-2,0,0,0,3)); SeekBar pi=seekbar(); playerBox.addView(pi,lp(-1,38,0,0,0,3)); pi.setProgress(50); pi.setOnSeekBarChangeListener(listener(false));
        TextView note=text("Arquivos originais não são apagados. Teste cada cópia antes de excluir um original. As cópias ficam só neste aparelho: desinstalar o app as apaga. Sem backup na nuvem.",13,MUTED); note.setLineSpacing(2,1); root.addView(note,lp(-1,-2,0,8,0,0));
    }
    private SeekBar seekbar(){ SeekBar s=new SeekBar(this); s.setMax(150); s.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT)); s.setThumbTintList(android.content.res.ColorStateList.valueOf(WHITE)); return s; }
    private SeekBar.OnSeekBarChangeListener listener(final boolean isSpeed){ return new SeekBar.OnSeekBarChangeListener(){ public void onProgressChanged(SeekBar b,int value,boolean user){ float x=(50+value)/100f; if(isSpeed){speed=x;speedLabel.setText("Velocidade: "+Math.round(x*100)+"%");}else{pitch=x;pitchLabel.setText("Tom: "+Math.round(x*100)+"%");} applyParams();} public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){} }; }
    private LinearLayout.LayoutParams lp(int w,int h,int l,int t,int r,int b){ LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h); p.setMargins(l,t,r,b); return p; }
    private void pickFiles(){ Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("audio/*"); i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,PICK_AUDIO); }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){ super.onActivityResult(requestCode,resultCode,data); if(requestCode!=PICK_AUDIO||resultCode!=RESULT_OK||data==null)return;
        ArrayList<Uri> uris=new ArrayList<>(); if(data.getClipData()!=null){ for(int n=0;n<data.getClipData().getItemCount();n++) uris.add(data.getClipData().getItemAt(n).getUri()); } else if(data.getData()!=null) uris.add(data.getData());
        if(uris.isEmpty())return; progress.setVisibility(View.VISIBLE); progress.setIndeterminate(true); status.setText("Preparando copia…");
        new Thread(() -> { int ok=0, fail=0; for(int n=0;n<uris.size();n++){ Uri uri=uris.get(n); final int index=n+1, total=uris.size(); String name=queryName(uri); long expected=querySize(uri); runOnUiThread(()->{progress.setIndeterminate(true);progress.setProgress(0);status.setText("Copiando "+index+" de "+total+": "+name);}); File dest=new File(songDir(),UUID.randomUUID().toString()+fileExtension(name));
                try(InputStream in=getContentResolver().openInputStream(uri); FileOutputStream out=new FileOutputStream(dest)){ if(in==null)throw new Exception("No se pudo abrir el archivo"); byte[] buf=new byte[65536]; long copied=0; int count; while((count=in.read(buf))!=-1){out.write(buf,0,count);copied+=count; final long bytes=copied, size=expected; runOnUiThread(()->{status.setText("Copiando "+index+" de "+total+": "+name+" — "+formatBytes(bytes)+(size>0?" / "+formatBytes(size):"")); if(size>0){progress.setIndeterminate(false);progress.setProgress((int)Math.min(100,bytes*100/size));}});} out.getFD().sync();
                    synchronized(tracks){tracks.add(new Track(name,dest.getName()));saveTracks();} ok++;
                }catch(Exception e){dest.delete();fail++;}
            } final int copied=ok, failed=fail; runOnUiThread(()->{progress.setVisibility(View.GONE); status.setText("Importação concluída: "+copied+" arquivo(s) copiado(s)"+(failed>0?", "+failed+" falha(s)":"")+"."); renderTracks();}); }).start();
    }
    private String queryName(Uri uri){ String name=null; try(Cursor c=getContentResolver().query(uri,null,null,null,null)){if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(OpenableColumns.DISPLAY_NAME);if(i>=0)name=c.getString(i);}}catch(Exception ignored){} if(name==null||name.trim().isEmpty())name="Áudio";return name; }
    private long querySize(Uri uri){ try(Cursor c=getContentResolver().query(uri,null,null,null,null)){if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(OpenableColumns.SIZE);if(i>=0&&!c.isNull(i))return c.getLong(i);}}catch(Exception ignored){} return -1; }
    private String formatBytes(long n){ if(n<1024)return n+" B"; if(n<1024*1024)return String.format(java.util.Locale.getDefault(),"%.1f KB",n/1024f); return String.format(java.util.Locale.getDefault(),"%.1f MB",n/(1024f*1024f)); }
    private String fileExtension(String name){int dot=name.lastIndexOf('.');if(dot<0||dot==name.length()-1)return ".audio";String ext=name.substring(dot+1).toLowerCase(java.util.Locale.ROOT);if(!ext.matches("[a-z0-9]{1,8}"))return ".audio";return "."+ext;}
    private File songDir(){File d=new File(getFilesDir(),"songs");if(!d.exists())d.mkdirs();return d;}
    private void saveTracks(){try{JSONArray a=new JSONArray();for(Track t:tracks){JSONObject o=new JSONObject();o.put("title",t.title);o.put("file",t.file);a.put(o);}getSharedPreferences("library",0).edit().putString("tracks",a.toString()).apply();}catch(Exception ignored){}}
    private void loadTracks(){try{JSONArray a=new JSONArray(getSharedPreferences("library",0).getString("tracks","[]"));for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);Track t=new Track(o.getString("title"),o.getString("file"));if(new File(songDir(),t.file).exists())tracks.add(t);}}catch(Exception ignored){} }
    private void renderTracks(){if(listBox==null)return;listBox.removeAllViews(); if(tracks.isEmpty()){TextView empty=text("Ainda não há músicas salvas neste aparelho.",14,MUTED);empty.setPadding(8,14,8,14);listBox.addView(empty);return;} for(int i=0;i<tracks.size();i++){final int ix=i;Track t=tracks.get(i); Button row=button("♫  "+t.title);row.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);row.setPadding(15,0,12,0);row.setTextSize(15);row.setBackground(rounded(PANEL,16));listBox.addView(row,lp(-1,54,0,0,0,7));row.setOnClickListener(v->playIndex(ix));} }
    private void playIndex(int index){ if(index<0||index>=tracks.size())return; releasePlayer(); current=index; Track t=tracks.get(index); nowPlaying.setText("♫  "+t.title); status.setText("Abrindo cópia salva neste aparelho…"); player=new MediaPlayer(); try{player.setDataSource(new File(songDir(),t.file).getAbsolutePath()); player.setOnPreparedListener(mp->{prepared=true;applyParams();mp.start();status.setText("Tocando a cópia offline");}); player.setOnCompletionListener(mp->{if(current<tracks.size()-1)playIndex(current+1);}); player.setOnErrorListener((mp,what,extra)->{status.setText("Não foi possível tocar este formato ou arquivo.");prepared=false;return true;}); player.prepareAsync();}catch(Exception e){status.setText("Erro ao abrir a faixa salva.");releasePlayer();} }
    private void applyParams(){ if(player!=null&&prepared){try{PlaybackParams p=new PlaybackParams();p.setSpeed(speed);p.setPitch(pitch);player.setPlaybackParams(p);}catch(Exception e){status.setText("Este aparelho não aplicou o ajuste de tom/velocidade.");}} }
    private void releasePlayer(){if(player!=null){try{player.reset();player.release();}catch(Exception ignored){}player=null;}prepared=false;}
    @Override protected void onDestroy(){releasePlayer();super.onDestroy();}
}
