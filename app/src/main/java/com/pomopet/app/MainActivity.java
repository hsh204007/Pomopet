package com.pomopet.app;

import android.Manifest;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.view.animation.DecelerateInterpolator;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int BLUE=0xff367cf5, SKY=0xff8ab6fc, BG=0xfff9fafb, INK=0xff20242c, GRAY=0xff737a86, WHITE=0xffffffff, PALE=0xffeef1f5;
    final Handler handler=new Handler(Looper.getMainLooper()); Store s; LinearLayout root,body,nav; Ring ring; TextView timerText; int tab=0,period=7,category=0,calendarOffset=0; boolean transition=false; boolean lastRunning=false,lastRest=false;
    // UI-only timeline: persisted timer/reward state is not modified by animation.
    View[] homeMotionViews;
    int[] captureHomeY(){
        if(homeMotionViews==null||(Build.VERSION.SDK_INT>=26&&!ValueAnimator.areAnimatorsEnabled()))return null;
        int[] y=new int[homeMotionViews.length];int[] xy=new int[2];
        for(int i=0;i<y.length;i++){View v=homeMotionViews[i];if(!v.isAttachedToWindow()||!v.isLaidOut())return null;v.getLocationOnScreen(xy);y[i]=xy[1];}
        return y;
    }
    void smoothHomeShift(int[] before){
        if(before==null||homeMotionViews==null||tab!=0)return;
        final View[] next=homeMotionViews; final View layout=body;
        layout.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            public boolean onPreDraw(){
                if(layout.getViewTreeObserver().isAlive())layout.getViewTreeObserver().removeOnPreDrawListener(this);
                if(!layout.isAttachedToWindow())return true;
                int[] xy=new int[2];for(int i=0;i<Math.min(before.length,next.length);i++){
                    View v=next[i];v.getLocationOnScreen(xy);v.setTranslationY(before[i]-xy[1]);
                    v.animate().translationY(0).setDuration(360).setInterpolator(new DecelerateInterpolator(1.6f)).start();
                }return true;
            }
        });
    }
    long focusMotionStart=0; float focusMotionFrom=0,focusMotionTo=0;
    boolean focusActive(){return s.running()&&!s.rest();}
    void syncFocusMotion(boolean wasFocus){
        boolean now=focusActive(); if(wasFocus==now)return;
        long t=SystemClock.uptimeMillis();
        float from=focusMotionStart==0?(wasFocus?1f:0f):FocusMotion.progress(t,focusMotionStart,focusMotionFrom,focusMotionTo);
        focusMotionStart=t;focusMotionFrom=from;focusMotionTo=now?1f:0f;
    }
    final String[] keys={"cap","bandana","bed","lamp","shelf","frame","ball","collar"};
    final String[] names={"블루 캡","스카프","푹신한 침대","스탠드","책장","발자국 액자","야구공","목걸이"};
    final int[] prices={300,300,500,600,800,400,150,200}; final int[] categories={1,1,2,2,2,2,3,1};
    private boolean resumed;
    private void scheduleTick(){
        handler.removeCallbacks(ticker);
        if(!resumed || !s.running())return;
        long ms=s.deepArmed()?s.deepRemaining():s.p.getLong("end",0)-System.currentTimeMillis();
        long delay=ms<=0?16:(ms-1)%1000+1;
        handler.postDelayed(ticker,Math.max(16L,delay));
    }
    final Runnable ticker=new Runnable(){
        public void run(){
            if(!resumed)return;
            boolean wasRest=s.rest();
            if(s.finishIfDue()){
                syncDeepService(false);
                TimerReceiver.schedule(MainActivity.this,s);
                TimerReceiver.notifyDone(MainActivity.this,s,wasRest);
                render();
                showPendingReward();
            }else if(lastRunning!=s.running()||lastRest!=s.rest()){
                render();
                showPendingReward();
            }else{
                if(ring!=null)ring.invalidate();
                if(timerText!=null){
                    String now=format(s.left());
                    if(!now.contentEquals(timerText.getText())){
                        timerText.setText(now);
                        timerText.setContentDescription("남은 시간 "+now);
                    }
                }
                scheduleTick();
            }
        }
    };
    @Override public void onCreate(Bundle b){super.onCreate(b);s=new Store(this);setContentView(R.layout.activity_main);root=findViewById(R.id.root);if(b!=null)tab=b.getInt("tab",0);if(!s.pet().equals(s.p.getString("pet","dog")))s.p.edit().putString("pet",s.pet()).apply();checkCompletion();render();if(!s.p.getBoolean("chosen",false))root.post(()->choosePet(true));}
    @Override protected void onResume(){super.onResume();resumed=true;if(DeepFocusService.active!=null)DeepFocusService.active.refreshScreen();checkCompletion();render();if(s.p.getBoolean("chosen",false))root.post(this::showPendingReward);}
    @Override protected void onPause(){resumed=false;handler.removeCallbacks(ticker);super.onPause();}
    @Override protected void onSaveInstanceState(Bundle b){b.putInt("tab",tab);super.onSaveInstanceState(b);}
    void checkCompletion(){boolean rest=s.rest();if(s.finishIfDue())TimerReceiver.notifyDone(this,s,rest);syncDeepService(false);TimerReceiver.schedule(this,s);}
    void syncDeepService(boolean start){Intent i=new Intent(this,DeepFocusService.class);if(!s.deepArmed()){if(DeepFocusService.active!=null)DeepFocusService.active.endSession();return;}if(start){try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}catch(RuntimeException ex){s.pause();Toast.makeText(this,"딥 포커스를 시작하지 못했어요. 다시 시도해 주세요.",Toast.LENGTH_LONG).show();}}}
    int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);} LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(1);return v;} LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(0);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    GradientDrawable bg(int c,float r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;}
    TextView text(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);v.setIncludeFontPadding(false);v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));return v;}
    TextView center(String t,int size,int color,boolean bold){TextView v=text(t,size,color,bold);v.setGravity(Gravity.CENTER);return v;}
    void space(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n)));} void hspace(LinearLayout l,int n){l.addView(new View(this),new LinearLayout.LayoutParams(dp(n),1));}
    void fill(LinearLayout l,View v,int height){l.addView(v,new LinearLayout.LayoutParams(-1,height<0?height:dp(height)));}
    void weighted(LinearLayout l,View v,int h){l.addView(v,new LinearLayout.LayoutParams(0,dp(h),1));}
    LinearLayout card(){LinearLayout c=column();c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(bg(WHITE,20));c.setElevation(0);return c;}
    TextView pill(String label,int color,int fg){TextView v=center(label,15,fg,true);v.setPadding(dp(12),dp(8),dp(12),dp(8));v.setBackground(bg(color,24));return v;}
    int asset(String key){return getResources().getIdentifier(key,"drawable",getPackageName());}
    View image(String key){
        if(key.endsWith("_idle")||key.endsWith("_study"))return new PetScene(this,s,false,key.substring(0,key.indexOf('_')),true);
        return new ItemArt(key);
    }
    class ItemArt extends View {
        final String key; final PetScene art;
        ItemArt(String key){super(MainActivity.this);this.key=key;art=new PetScene(MainActivity.this,s,false,s.pet(),true);setContentDescription(names[index(key)]);}
        @Override protected void onDraw(Canvas c){float side=Math.min(getWidth(),getHeight())*.90f;c.save();c.translate((getWidth()-side)/2,(getHeight()-side)/2);art.drawItem(c,key,side);c.restore();}
    }
    void tapStyle(View v,int color,float radius){v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20397bc8),bg(color,radius),null));}
    void changeTab(int a){if(tab==a)return;tab=a;transition=true;render();}
    void addHead(String title,String action,Runnable run){LinearLayout h=row();Icon paw=new Icon(tab==0?"paw":tab==1?"paw":tab==2?"chart":"shop",BLUE);TextView t=text(title,27,INK,true);h.addView(t,new LinearLayout.LayoutParams(0,dp(50),1));if(action.equals("coins")){TextView v=pill("●  "+s.coins(),WHITE,INK);h.addView(v);v.setOnClickListener(x->{changeTab(3);});}else {Icon v=iconButton(action,"설정",48,WHITE,GRAY,run);h.addView(v,new LinearLayout.LayoutParams(dp(46),dp(46)));}fill(body,h,58);space(body,10);}
    Icon iconButton(String key,String desc,int size,int color,int fg,Runnable action){Icon v=new Icon(key,fg);v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20397bc8),bg(color,size/2f),null));v.setContentDescription(desc);v.setClickable(true);v.setOnClickListener(x->action.run());return v;}
    void render(){if(root==null)return;scheduleTick();lastRunning=s.running();lastRest=s.rest();ring=null;timerText=null;homeMotionViews=null;root.removeAllViews();root.setBackgroundColor(BG);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=column();body.setPadding(dp(20),dp(8),dp(20),dp(20));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(tab==0)home();else if(tab==1)pet();else if(tab==2)stats();else shop();
        if(transition){transition=false;if(Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled()){body.setAlpha(.72f);body.animate().alpha(1f).setDuration(160).start();}}
        View rule=new View(this);rule.setBackgroundColor(0xffe9edf2);root.addView(rule,new LinearLayout.LayoutParams(-1,dp(1)));nav=row();nav.setPadding(dp(12),dp(4),dp(12),dp(4));nav.setBackgroundColor(WHITE);
        String[] icons={"home","paw","chart","shop"},labels={"집중","펫","기록","상점"};
        for(int i=0;i<4;i++){final int a=i;LinearLayout item=column();item.setGravity(Gravity.CENTER);Icon v=new Icon(icons[i],tab==i?BLUE:GRAY);item.addView(v,new LinearLayout.LayoutParams(dp(48),dp(32)));item.setContentDescription(labels[i]);item.setSelected(tab==i);item.setOnClickListener(x->{x.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);changeTab(a);});weighted(nav,item,54);}
        root.addView(nav,new LinearLayout.LayoutParams(-1,dp(60)));if(tab==0&&s.running()){nav.setVisibility(View.GONE);rule.setVisibility(View.GONE);}
    }
    String format(int sec){return String.format(Locale.US,"%02d:%02d",sec/60,sec%60);}
    void toggle(){int[] before=captureHomeY();root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);checkCompletion();boolean wasFocus=focusActive();if(s.running()){s.pause();syncDeepService(false);}else{s.start();syncDeepService(true);if(Build.VERSION.SDK_INT>=33&&s.p.getBoolean("notifications",true)&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED&&!s.p.getBoolean("askedNotif",false)){s.p.edit().putBoolean("askedNotif",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);}}syncFocusMotion(wasFocus);TimerReceiver.schedule(this,s);render();smoothHomeShift(before);}
    void cancel(boolean next){checkCompletion();Runnable act=()->{boolean wasFocus=focusActive();s.reset(true,next);syncDeepService(false);syncFocusMotion(wasFocus);TimerReceiver.schedule(this,s);render();};if((s.running()||s.left()<s.duration())&&!s.rest())new AlertDialog.Builder(this).setTitle("집중을 중단할까요?").setMessage("이번 집중은 기록되지 않아요.").setNegativeButton("계속",null).setPositiveButton("중단",(d,w)->act.run()).show();else act.run();}
    void flexSpace(LinearLayout l){l.addView(new View(this),new LinearLayout.LayoutParams(1,0,1f));}
    void home(){
        boolean active=s.running();
        LinearLayout h=row();TextView logo=text("pomopet",25,INK,true);logo.setLetterSpacing(-.05f);h.addView(logo,new LinearLayout.LayoutParams(0,dp(48),1));
        Icon config=iconButton("settings","설정",48,BG,GRAY,this::settings);h.addView(config,new LinearLayout.LayoutParams(dp(48),dp(48)));fill(body,h,52);
        LinearLayout mode=row();mode.setGravity(Gravity.CENTER);String[] labels={"집중","휴식"};
        for(int i=0;i<2;i++){final boolean rest=i==1;TextView choice=pill(labels[i],s.rest()==rest?PALE:BG,s.rest()==rest?INK:GRAY);mode.addView(choice,new LinearLayout.LayoutParams(dp(82),dp(36)));choice.setOnClickListener(v->{if(s.rest()!=rest)cancel(true);});}fill(body,mode,40);
        flexSpace(body);
        PetScene pet=new PetScene(this,s,false);
        if(focusMotionStart!=0&&focusMotionTo==(focusActive()?1f:0f))pet.setFocusMotion(focusMotionStart,focusMotionFrom,focusMotionTo);
        else focusMotionStart=0;
        int screenH=(int)(getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density);
        int sh=Math.max(160,Math.min(280,screenH-445));fill(body,pet,sh);
        space(body,5);timerText=center(format(s.left()),68,INK,true);timerText.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));timerText.setLetterSpacing(-.055f);timerText.setContentDescription("남은 시간 "+format(s.left()));timerText.setOnClickListener(v->settings());fill(body,timerText,83);
        ring=new Ring();LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(4));rp.setMargins(dp(80),0,dp(80),0);body.addView(ring,rp);space(body,20);
        LinearLayout controls=row();controls.setGravity(Gravity.CENTER);
        Icon reset=iconButton("reset","초기화",48,BG,GRAY,()->cancel(false));controls.addView(reset,new LinearLayout.LayoutParams(dp(48),dp(48)));hspace(controls,12);
        TextView play=center(active?"잠시 멈추기":s.left()<s.duration()?"계속하기":s.rest()?"휴식 시작":"집중 시작",17,WHITE,true);tapStyle(play,BLUE,28);play.setOnClickListener(v->toggle());weighted(controls,play,56);hspace(controls,12);
        Icon skip=iconButton("skip","다음 단계",48,BG,GRAY,()->cancel(true));controls.addView(skip,new LinearLayout.LayoutParams(dp(48),dp(48)));fill(body,controls,58);
        homeMotionViews=new View[]{pet,timerText,ring,controls};
        flexSpace(body);
        if(!active&&s.deepMode()&&!s.rest()){TextView footer=center("☾  딥 포커스 · 화면을 끄면 시작",13,GRAY,false);footer.setOnClickListener(v->settings());fill(body,footer,44);}
        else if(!active){String task=s.p.getString("task","");TextView footer=center(task.isEmpty()?"오늘 "+s.minutes(s.date(0))+"분 집중  ·  목표 추가":task,13,GRAY,false);footer.setMaxLines(1);footer.setEllipsize(android.text.TextUtils.TruncateAt.END);footer.setOnClickListener(v->taskDialog());fill(body,footer,44);}
        else{TextView footer=center(s.rest()?"잠깐 쉬어가요":s.deepArmed()?"☾  화면을 끄면 시간이 흘러요":"함께 집중하고 있어요",13,GRAY,false);fill(body,footer,44);}
    }
    void metrics(int streak,int count){LinearLayout r=row();LinearLayout c=card();c.setGravity(Gravity.CENTER_VERTICAL);c.addView(text("연속 집중",12,GRAY,false));space(c,5);c.addView(text(streak+"일",25,INK,true));weighted(r,c,81);hspace(r,10);LinearLayout d=card();d.setGravity(Gravity.CENTER_VERTICAL);d.addView(text("집중 완료",12,GRAY,false));space(d,5);d.addView(text(count+"회",25,INK,true));weighted(r,d,81);fill(body,r,83);}
    void pet(){addHead(s.name(),"coins",()->{});LinearLayout level=row();TextView lv=pill("Lv. "+s.level(),0xffe5eef9,BLUE);level.addView(lv);hspace(level,10);TextView xp=text((s.xp()%100)+" / 100 XP",12,GRAY,true);level.addView(xp,new LinearLayout.LayoutParams(0,dp(34),1));TextView heart=pill("♥ "+s.happy(),WHITE,0xffc86e78);level.addView(heart);fill(body,level,42);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(100);bar.setProgress(s.xp()%100);bar.setProgressTintList(ColorStateList.valueOf(BLUE));bar.setProgressBackgroundTintList(ColorStateList.valueOf(PALE));fill(body,bar,12);space(body,15);
        FrameLayout scene=new FrameLayout(this);scene.setBackground(bg(WHITE,28));scene.setClipToOutline(true);PetScene roomPet=new PetScene(this,s,true);scene.addView(roomPet,new FrameLayout.LayoutParams(-1,-1));int ht=Math.min(410,Math.max(285,(int)(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density)*95/100));fill(body,scene,Math.min(ht,310));space(body,14);
        if(s.equipped("ball")){
            TextView play=pill("공 던지기",PALE,BLUE);
            play.setOnClickListener(v->roomPet.throwBall());
            fill(body,play,46);
            space(body,10);
            roomPet.setContentDescription(s.name()+"의 방. 공을 누르거나 드래그해서 던져 보세요.");
        }
        LinearLayout items=row();for(int i=0;i<3;i++){String k=new String[]{"collar","ball","bed"}[i];LinearLayout c=card();c.setPadding(dp(8),dp(8),dp(8),dp(8));fill(c,image(k),62);c.addView(center(s.owned(k)?(s.equipped(k)?"✓":"＋"):"잠금",12,s.equipped(k)?BLUE:GRAY,true));weighted(items,c,94);c.setOnClickListener(v->itemClick(index(k)));if(i<2)hspace(items,8);}fill(body,items,96);space(body,14);
        LinearLayout actions=row();TextView change=pill("펫 변경",WHITE,GRAY),inv=pill("보유 아이템",WHITE,BLUE);weighted(actions,change,44);hspace(actions,8);weighted(actions,inv,44);change.setOnClickListener(v->choosePet(false));inv.setOnClickListener(v->inventory());fill(body,actions,46);
    }
    void showPendingReward(){if(isFinishing()||!s.p.getBoolean("completion_pending",false))return;boolean rest=s.p.getBoolean("completion_rest",false);int minutes=s.p.getInt("completion_minutes",0);s.p.edit().putBoolean("completion_pending",false).apply();reward(rest,minutes);}
    void reward(boolean rest,int minutes){
        if(isFinishing())return;
        LinearLayout panel=column();panel.setPadding(dp(24),dp(12),dp(24),dp(8));panel.setGravity(Gravity.CENTER);PetScene art=new PetScene(this,s,false);art.setBackground(bg(0xffeaf1fa,24));art.setClipToOutline(true);fill(panel,art,176);space(panel,18);panel.addView(center(rest?"다시 시작해 볼까요?":"오늘도 한 걸음!",22,INK,true));space(panel,8);panel.addView(center(rest?"휴식이 끝났어요.":"+"+(minutes*2)+" 코인     +"+minutes+" XP",14,GRAY,false));space(panel,12);AlertDialog d=new AlertDialog.Builder(this).setView(panel).setPositiveButton("좋아요",null).create();d.show();art.celebrate();
    }
    int index(String k){for(int i=0;i<keys.length;i++)if(keys[i].equals(k))return i;return 0;}
    void stats(){addHead("기록","settings",this::settings);LinearLayout seg=row();seg.setPadding(dp(4),dp(4),dp(4),dp(4));seg.setBackground(bg(PALE,24));for(int n:new int[]{7,30}){TextView t=pill(n+"일",period==n?WHITE:PALE,period==n?BLUE:GRAY);weighted(seg,t,40);t.setOnClickListener(v->{period=n;render();});}fill(body,seg,48);space(body,15);int total=0,count=0;for(int i=0;i<period;i++){total+=s.minutes(s.date(-i));count+=s.count(s.date(-i));}LinearLayout c=card();c.addView(text("집중 시간",13,GRAY,true));space(c,9);c.addView(text((total/60)+"시간 "+(total%60)+"분",34,INK,true));space(c,12);fill(c,new Bars(),125);fill(body,c,220);space(body,12);metrics(s.streak(),count);space(body,14);LinearLayout cal=card();LinearLayout head=row();TextView label=text("▦  "+s.date(calendarOffset-13).substring(5)+" ~ "+s.date(calendarOffset).substring(5),14,GRAY,true);head.addView(label,new LinearLayout.LayoutParams(0,dp(34),1));for(int delta:new int[]{-14,14}){Icon a=iconButton(delta<0?"left":"right","날짜 이동",36,WHITE,GRAY,()->{calendarOffset=Math.min(0,calendarOffset+delta);render();});head.addView(a,new LinearLayout.LayoutParams(dp(36),dp(36)));}fill(cal,head,36);space(cal,10);for(int week=0;week<2;week++){LinearLayout r=row();for(int day=0;day<7;day++){int off=calendarOffset-13+week*7+day;boolean done=s.minutes(s.date(off))>0;LinearLayout cell=column();cell.setGravity(Gravity.CENTER);TextView dot=center(done?"✓":"·",17,done?WHITE:GRAY,true);dot.setBackground(bg(done?BLUE:PALE,20));cell.addView(dot,new LinearLayout.LayoutParams(dp(30),dp(30)));cell.addView(center(s.date(off).substring(8),10,GRAY,false));weighted(r,cell,52);cell.setOnClickListener(v->new AlertDialog.Builder(this).setTitle(s.date(off)).setMessage(s.minutes(s.date(off))+"분 · "+s.count(s.date(off))+"회").setPositiveButton("확인",null).show());}fill(cal,r,52);}fill(body,cal,-2);}
    void shop(){addHead("상점","coins",()->{});LinearLayout cats=row();String[] cat={"전체","모자","가구","장난감"};String[] glyph={"전체","의상","가구","놀이"};for(int i=0;i<4;i++){final int a=i;TextView t=pill(glyph[i],category==i?BLUE:PALE,category==i?WHITE:GRAY);t.setContentDescription(cat[i]);weighted(cats,t,44);t.setOnClickListener(v->{category=a;render();});if(i<3)hspace(cats,7);}fill(body,cats,48);space(body,12);ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<keys.length;i++)if(category==0||categories[i]==category)ids.add(i);for(int j=0;j<ids.size();j+=2){LinearLayout r=row();for(int z=0;z<2;z++){if(z==1)hspace(r,10);if(j+z>=ids.size()){weighted(r,new View(this),176);continue;}int i=ids.get(j+z);LinearLayout c=card();c.setPadding(dp(10),dp(9),dp(10),dp(9));fill(c,image(keys[i]),91);space(c,4);c.addView(center(names[i],12,INK,true));space(c,4);TextView price=pill(s.owned(keys[i])?(s.equipped(keys[i])?(categories[i]==1?"✓ 착용 중":"✓ 배치 중"):"✓ 보유"):"●  "+prices[i],0xffeaf1fa,INK);fill(c,price,36);weighted(r,c,176);c.setContentDescription(names[i]+" "+prices[i]+" 코인");c.setOnClickListener(v->itemClick(i));}fill(body,r,180);space(body,10);}}
    void itemClick(int i){String k=keys[i];if(s.owned(k)){new AlertDialog.Builder(this).setTitle(names[i]).setMessage(s.equipped(k)?"해제할까요?":categories[i]==1?"착용할까요?":"방에 배치할까요?").setNegativeButton("취소",null).setPositiveButton(s.equipped(k)?"해제":categories[i]==1?"착용":"배치",(d,w)->{s.equip(k);render();}).show();return;}new AlertDialog.Builder(this).setTitle(names[i]).setMessage("●  "+prices[i]+"  /  보유 "+s.coins()).setNegativeButton("취소",null).setPositiveButton("구매",(d,w)->{if(s.buy(k,prices[i])){s.equip(k);Toast.makeText(this,"구매 완료",Toast.LENGTH_SHORT).show();render();}else Toast.makeText(this,"코인이 부족해요.",Toast.LENGTH_SHORT).show();}).show();}
    void inventory(){ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<keys.length;i++)if(s.owned(keys[i])){ids.add(i);labels.add((s.equipped(keys[i])?"✓ ":"")+names[i]);}if(ids.isEmpty()){new AlertDialog.Builder(this).setTitle("보유 아이템").setMessage("아직 아이템이 없어요.").setPositiveButton("상점",(d,w)->{changeTab(3);}).setNegativeButton("닫기",null).show();return;}new AlertDialog.Builder(this).setTitle("보유 아이템").setItems(labels.toArray(new String[0]),(d,w)->itemClick(ids.get(w))).show();}
    void choosePet(boolean first){LinearLayout l=column();l.setPadding(dp(18),dp(6),dp(18),dp(12));String[] pets={"dog","cat"},label={"강아지","고양이"};final String[] chosen={s.pet()};LinearLayout r=row();ArrayList<LinearLayout> cards=new ArrayList<>();for(int i=0;i<pets.length;i++){final int a=i;LinearLayout c=column();c.setGravity(Gravity.CENTER);c.setPadding(dp(4),dp(4),dp(4),dp(4));c.setBackground(bg(chosen[0].equals(pets[i])?0xffe5eef9:BG,16));fill(c,image(pets[i]+"_idle"),110);c.addView(center(label[i],12,INK,true));weighted(r,c,148);cards.add(c);c.setOnClickListener(v->{chosen[0]=pets[a];for(int j=0;j<pets.length;j++)cards.get(j).setBackground(bg(j==a?0xffe5eef9:BG,16));});if(i<pets.length-1)hspace(r,8);}fill(l,r,150);space(l,15);EditText name=new EditText(this);name.setSingleLine();name.setHint("펫 이름");name.setText(s.name());fill(l,name,48);AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(first?"함께할 친구를 골라요":"내 펫").setView(l).setPositiveButton("완료",(d,w)->{String n=name.getText().toString().trim();s.p.edit().putString("pet",chosen[0]).putString("name",n.isEmpty()?"뽀모":n).putBoolean("chosen",true).apply();render();});if(!first)b.setNegativeButton("취소",null);else b.setCancelable(false);b.show();}
    void taskDialog(){EditText input=new EditText(this);input.setSingleLine();input.setHint("오늘 할 일");input.setText(s.p.getString("task",""));new AlertDialog.Builder(this).setTitle("오늘의 목표").setView(input).setNeutralButton("지우기",(d,w)->{s.p.edit().remove("task").apply();render();}).setPositiveButton("저장",(d,w)->{s.p.edit().putString("task",input.getText().toString().trim()).apply();render();}).setNegativeButton("취소",null).show();}
    void settings(){LinearLayout l=column();l.setPadding(dp(22),dp(8),dp(22),dp(10));NumberPicker f=new NumberPicker(this),b=new NumberPicker(this);f.setMinValue(1);f.setMaxValue(120);f.setValue(s.focus());b.setMinValue(1);b.setMaxValue(60);b.setValue(s.breakMin());LinearLayout r=row();LinearLayout a=column(),z=column();a.addView(center("집중 (분)",14,GRAY,true));fill(a,f,130);z.addView(center("휴식 (분)",14,GRAY,true));fill(z,b,130);weighted(r,a,160);weighted(r,z,160);fill(l,r,165);Switch sw=new Switch(this);sw.setText("완료 알림");sw.setChecked(s.p.getBoolean("notifications",true));fill(l,sw,48);Switch deep=new Switch(this);deep.setText("딥 포커스");deep.setChecked(s.deepMode());deep.setEnabled(!s.running());fill(l,deep,48);TextView help=text(s.running()?"진행 중에는 집중 모드를 변경할 수 없어요.":"집중 중 화면을 껐을 때만 시간이 흘러요.",12,GRAY,false);fill(l,help,36);new AlertDialog.Builder(this).setTitle("설정").setView(l).setNegativeButton("취소",null).setPositiveButton("저장",(d,w)->{f.clearFocus();b.clearFocus();boolean untouched=!s.running()&&s.left()==s.duration();s.p.edit().putInt("focus",f.getValue()).putInt("break",b.getValue()).putBoolean("notifications",sw.isChecked()).putBoolean("deep_mode",deep.isChecked()).apply();if(untouched)s.reset(false,false);if(sw.isChecked()&&Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);render();}).show();}
    class Ring extends View{Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);Ring(){super(MainActivity.this);setContentDescription("집중 진행률");}@Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setColor(PALE);p.setShader(null);c.drawRoundRect(0,0,w,h,h/2,h/2,p);long end=s.p.getLong("end",0);float remaining=s.deepArmed()?s.deepRemaining()/1000f:end>0?Math.max(0,(end-System.currentTimeMillis())/1000f):s.left();float progress=Math.max(0,Math.min(1,1-remaining/Math.max(1,s.duration())));if(progress>0){p.setColor(BLUE);c.drawRoundRect(0,0,Math.max(h,progress*w),h,h/2,h/2,p);p.setShader(null);}}}
    class Bars extends View{Paint p=new Paint(3);float amount=1;ValueAnimator a;Bars(){super(MainActivity.this);if(android.os.Build.VERSION.SDK_INT<26||ValueAnimator.areAnimatorsEnabled()){a=ValueAnimator.ofFloat(0,1);a.setDuration(480);a.setInterpolator(new DecelerateInterpolator());a.addUpdateListener(v->{amount=(float)v.getAnimatedValue();invalidate();});a.start();}} @Override protected void onDetachedFromWindow(){if(a!=null)a.cancel();super.onDetachedFromWindow();}@Override protected void onDraw(Canvas c){int n=period==7?7:6;int[] v=new int[n];int max=1;for(int i=0;i<n;i++){if(period==7)v[i]=s.minutes(s.date(i-6));else for(int d=0;d<5;d++)v[i]+=s.minutes(s.date(-29+i*5+d));max=Math.max(max,v[i]);}float step=getWidth()/(float)n,base=getHeight()-dp(20);for(int i=0;i<n;i++){float h=Math.max(dp(4),base*v[i]/max*amount),x=i*step+step*.22f;p.setColor(i==n-1?BLUE:0xffb9d0e9);c.drawRoundRect(x,base-h,x+step*.56f,base,dp(7),dp(7),p);p.setColor(GRAY);p.setTextSize(dp(10));p.setTextAlign(Paint.Align.CENTER);c.drawText(s.date(period==7?i-6:-25+i*5).substring(8),i*step+step/2,getHeight()-dp(3),p);}}}
    class Icon extends View{String key;int color;Paint p=new Paint(3);Icon(String k,int c){super(MainActivity.this);key=k;color=c;}void line(Canvas c,float x,float y,float a,float b){c.drawLine(x,y,a,b,p);}void path(Canvas c,float...xy){Path t=new Path();t.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)t.lineTo(xy[i],xy[i+1]);c.drawPath(t,p);}void fillPath(Canvas c,float...xy){p.setStyle(Paint.Style.FILL);Path t=new Path();t.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)t.lineTo(xy[i],xy[i+1]);t.close();c.drawPath(t,p);} @Override protected void onDraw(Canvas c){super.onDraw(c);float side=Math.min(getWidth(),getHeight())*.61f;c.save();c.translate((getWidth()-side)/2,(getHeight()-side)/2);c.scale(side/24,side/24);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.1f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);switch(key){case "home":path(c,2,11,12,2,22,11,20,11,20,21,15,21,15,15,9,15,9,21,4,21,4,11,2,11);break;case "paw":p.setStyle(Paint.Style.FILL);c.drawOval(5,12,19,23,p);c.drawOval(0,7,6,15,p);c.drawOval(5,1,11,10,p);c.drawOval(13,1,19,10,p);c.drawOval(18,7,24,15,p);break;case "chart":p.setStyle(Paint.Style.FILL);c.drawRoundRect(3,13,7,22,2,2,p);c.drawRoundRect(10,8,14,22,2,2,p);c.drawRoundRect(17,2,21,22,2,2,p);break;case "shop":path(c,3,11,3,21,21,21,21,11);path(c,1,8,4,3,20,3,23,8,23,11,19,12,15,10,12,12,9,10,5,12,1,11,1,8);path(c,9,21,9,15,15,15,15,21);break;case "play":fillPath(c,7,3,21,12,7,21);break;case "pause":p.setStyle(Paint.Style.FILL);c.drawRoundRect(5,4,10,20,2,2,p);c.drawRoundRect(14,4,19,20,2,2,p);break;case "skip":fillPath(c,3,5,12,12,3,19);fillPath(c,12,5,21,12,12,19);break;case "reset":c.drawArc(3,3,21,21,-50,305,false,p);path(c,15,2,21,3,21,9);break;case "settings":c.drawCircle(12,12,4,p);for(int j=0;j<8;j++){c.save();c.rotate(j*45,12,12);line(c,12,2,12,5);c.restore();}c.drawCircle(12,12,8,p);break;case "left":path(c,15,5,8,12,15,19);break;case "right":path(c,9,5,16,12,9,19);break;}c.restore();}}
}
