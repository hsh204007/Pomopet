package com.pomopet.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Original vector artwork. All character parts are drawn independently in logical coordinates. */
public final class PetScene extends View {
    private final Store store;
    private final String species;
    private final boolean room, thumbnail;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    private long start = SystemClock.uptimeMillis(), touched = -10000;
    private boolean reduced;
    private long celebration = -10000;
    private long focusStart=0;
    private float focusFrom,focusTo;
    void setFocusMotion(long start,float from,float to){focusStart=start;focusFrom=from;focusTo=to;invalidate();}
    private static final int[] BOOK_COLORS={0xff82aec8,0xffb6cfae,0xffe1a6a3,0xffe9c17e,0xff8ba5c8};
    private static final int[] CONFETTI={0xffe6ab71,0xff8db6e7,0xffe6a1ab,0xff9bc7b3};
    private static final int[] SIDES={-1,1};
    private final Runnable nextFrame = this::invalidate;
    static final int BLUE=0xff4286d7, DARK=0xff364457, CREAM=0xfffff5e6, TAN=0xffd49b72;
    PetScene(Context c, Store s, boolean room) { this(c,s,room,s.pet(),false); }
    PetScene(Context c, Store s, boolean room, String type, boolean thumb) {
        super(c); this.store=s; this.room=room; this.species="cat".equals(type)?"cat":"dog"; this.thumbnail=thumb;
        setContentDescription(thumb?type:s.name()+"의 움직이는 "+(room?"방":"집중 공간"));
        reduced=android.os.Build.VERSION.SDK_INT>=26 && !ValueAnimator.areAnimatorsEnabled();

        if(!thumb) { setOnClickListener(v->{touched=SystemClock.uptimeMillis();if(reduced)postInvalidateDelayed(1400);performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);invalidate();}); }
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(nextFrame);
        super.onDetachedFromWindow();
    }
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);
        if(nextFrame==null)return;
        removeCallbacks(nextFrame);
        if(visibility==VISIBLE)invalidate();
    }
    private void scheduleFrame(long now,boolean playing,boolean happy,boolean running){
        if(thumbnail || reduced || !isAttachedToWindow() || getWindowVisibility()!=VISIBLE)return;
        removeCallbacks(nextFrame);
        boolean transitioning=!room && focusStart!=0 && now-focusStart<FocusMotion.DURATION_MS;
        long last=Math.max(start,Math.max(touched,celebration));
        long delay=FramePacing.delay(now-last,playing || happy || transitioning || now-celebration<2400,running);
        if(delay==0)postOnAnimation(nextFrame);
        else if(delay>0)postOnAnimationDelayed(nextFrame,delay);
    }
    void celebrate(){celebration=SystemClock.uptimeMillis();touched=celebration;invalidate();}
    private void color(int c){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(c);}
    private void oval(Canvas c,float l,float t,float rr,float b,int col){color(col);c.drawOval(l,t,rr,b,p);}
    private void circle(Canvas c,float x,float y,float rad,int col){color(col);c.drawCircle(x,y,rad,p);}
    private void rect(Canvas c,float l,float t,float rr,float b,float rad,int col){color(col);c.drawRoundRect(l,t,rr,b,rad,rad,p);}
    private void gradOval(Canvas c,float l,float t,float rr,float b,int top,int bottom){oval(c,l,t,rr,b,top);}
    private void line(Canvas c,float x,float y,float xx,float yy,float w,int col){color(col);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,xx,yy,p);}
    private void shape(Canvas c,int col,float... a){color(col);path.reset();path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);path.close();c.drawPath(path,p);}
    private void curve(Canvas c,int col,float x,float y,float a,float b,float d,float e,float f,float g,float aa,float bb,float dd,float ee,float ff,float gg){color(col);path.reset();path.moveTo(x,y);path.cubicTo(a,b,d,e,f,g);path.cubicTo(aa,bb,dd,ee,ff,gg);path.close();c.drawPath(path,p);}
    private void smile(Canvas c,float x,float y,float w,int col){color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(2.6f);c.drawArc(x-w/2,y-w*.45f,x+w/2,y+w*.35f,15,150,false,p);p.setStyle(Paint.Style.FILL);}
    private static float sin(float v){return (float)Math.sin(v);}
    private static float clamp(float v){return Math.max(0,Math.min(1,v));}
    private final FetchMotion fetch=new FetchMotion();
    private long thrown=-1;
    private boolean holding;
    private float dragX,dragY,downX,downY;

    void throwBall(){
        if(!holding)launch(FetchMotion.HOME_X,FetchMotion.HOME_Y,52);
    }
    private void launch(float x,float y,float target){
        if(!room || !store.equipped("ball") || thrown>=0)return;
        fetch.launch(x,y,target);
        thrown=SystemClock.uptimeMillis();
        touched=-10000;
        performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        invalidate();
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent event){
        if(!room || !store.equipped("ball"))return super.onTouchEvent(event);
        if(thrown>=0)return true;
        float scale=Math.min(getWidth()/320f,getHeight()/330f);
        if(scale<=0)return false;
        float x=(event.getX()-getWidth()/2f)/scale+160;
        float y=(event.getY()-getHeight()/2f)/scale+165;
        if(event.getActionMasked()==android.view.MotionEvent.ACTION_DOWN &&
           Math.hypot(x-FetchMotion.HOME_X,y-FetchMotion.HOME_Y)<=30){
            holding=true;
            downX=x;downY=y;
            dragX=FetchMotion.HOME_X;dragY=FetchMotion.HOME_Y;
            getParent().requestDisallowInterceptTouchEvent(true);
            return true;
        }
        if(!holding)return super.onTouchEvent(event);
        dragX=Math.max(18,Math.min(302,x));
        dragY=Math.max(18,Math.min(312,y));
        switch(event.getActionMasked()){
            case android.view.MotionEvent.ACTION_UP:
                holding=false;
                getParent().requestDisallowInterceptTouchEvent(false);
                if(Math.hypot(x-downX,y-downY)<9)throwBall();
                else launch(dragX,dragY,Math.abs(x-downX)<22?52:dragX+(dragX-downX)*.55f);
                break;
            case android.view.MotionEvent.ACTION_CANCEL:
                holding=false;
                getParent().requestDisallowInterceptTouchEvent(false);
                break;
        }
        invalidate();
        return true;
    }
    private void baseball(Canvas c,float x,float y,float size,float angle){
        c.save();
        c.translate(x,y);
        c.rotate(angle);
        c.scale(size/100,size/100);
        c.translate(-50,-50);
        ballArt(c);
        c.restore();
    }
    @Override protected void onDraw(Canvas c){super.onDraw(c);float t=reduced||thumbnail?0:(SystemClock.uptimeMillis()-start)/1000f;
        long now=SystemClock.uptimeMillis();
        if(thrown>=0 && now-thrown>=FetchMotion.END){
            thrown=-1;
            touched=now;
            if(reduced)postInvalidateDelayed(1400);
        }
        boolean playing=thrown>=0;
        float tap=(SystemClock.uptimeMillis()-touched)/1000f;
        boolean happy=tap>=0&&tap<1.35f;
        boolean study=store.running()&&!store.rest()&&!room&&!thumbnail;
        boolean rest=store.rest()&&store.running()&&!room&&!thumbnail;
        scheduleFrame(now,playing,happy,study||rest);
        float focus=study?1f:0f;
        if(!room&&!thumbnail&&!reduced&&focusStart!=0&&focusTo==focus)focus=FocusMotion.progress(SystemClock.uptimeMillis(),focusStart,focusFrom,focusTo);
        float pose=FocusMotion.pose(focus);
        float bounce=happy?-5*sin((float)Math.PI*clamp(tap/1.0f)):0;
        float w=getWidth(),h=getHeight();float logicalH=room?330:230;
        float scale=Math.min(w/320f,h/logicalH);
        if(!thumbnail&&room){color(0xfff5f6f8);c.drawRect(0,0,w,h,p);}
        c.save();c.translate((w-320*scale)/2,(h-logicalH*scale)/2);c.scale(scale,scale);
        if(room&&!thumbnail)background(c,t,logicalH,study,rest); else if(!thumbnail){circle(c,160,113,105,0xffeef2f8);circle(c,160,113,92,0xfff4f6fa);
            // One quiet pulse as the book opens, not a continuous distraction.
            float glow=FocusMotion.glow(focus);
            if(glow>0){color(((int)(54*glow)<<24)|0x008ab6fc);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);c.drawCircle(160,113,93+12*FocusMotion.phase(focus,.32f,1f),p);p.setStyle(Paint.Style.FILL);}
        }
        float ground=room?269:184;
        float growth=0.94f+Math.min(1f,Math.max(0,store.xp()/700f))*.12f;
        float petScale=thumbnail?1.23f:(room?1.14f:1.05f)*growth;
        if(playing){
            long age=now-thrown;
            fetch.sample(reduced?(age<1200?1100:1700):age,petScale,species.equals("cat"));
            if(reduced)postInvalidateDelayed(age<1200?1200-age:FetchMotion.END-age);
        }
        c.save();
        if(playing){
            c.translate(fetch.x,fetch.y);
            c.rotate(fetch.lean);
            c.scale(fetch.size,fetch.size);
        }else{
            c.translate(160,ground+bounce+3*pose);
            c.scale(petScale*(1+.025f*pose),petScale*(1-.035f*pose));
        }
        character(c,t,study,rest,happy,focus);
        c.restore();
        if(room && store.equipped("ball")){
            if(playing)baseball(c,fetch.ballX,fetch.ballY,fetch.ballSize,fetch.spin);
            else if(holding)baseball(c,dragX,dragY,34,0);
            else {
                oval(c,241,291,269,297,0x220f172a);
                baseball(c,FetchMotion.HOME_X,FetchMotion.HOME_Y,34,0);
            }
        }
        if(!thumbnail&&!room){
            float shine=FocusMotion.glow(focus);
            if(shine>0){float rise=FocusMotion.phase(focus,.36f,1f);spark(c,102-6*rise,ground-142-12*rise,5*shine,shine);spark(c,222+7*rise,ground-134-16*rise,6*shine,shine);spark(c,236,ground-111-9*rise,3*shine,shine);}
        }
        if(happy&&!thumbnail){for(int i=0;i<3;i++){float k=clamp(tap/1.25f);float x=160+(i-1)*43+sin(tap*5+i)*3;float y=ground-133-k*36-i%2*13;heart(c,x,y,8+3*sin(k*3),((int)(255*(1-k))<<24)|0x00e58a87);}}
        if(!thumbnail && rest){for(int i=0;i<2;i++){float f=(t*.23f+i*.5f)%1;float x=224+f*11,y=ground-108-f*40; color(((int)(150*(1-f))<<24)|0x005e7c9c);p.setTextSize(11+f*5);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));c.drawText("z",x,y,p);}}
        if(!thumbnail&&!reduced){float age=(SystemClock.uptimeMillis()-celebration)/1000f;if(age>=0&&age<2.4f){float f=age/2.4f;for(int i=0;i<22;i++){float x=160+sin(i*2.37f)*(32+f*132),y=logicalH*.52f-(30+i%5*8)*sin((float)Math.PI*f)+f*f*100;c.save();c.rotate(i*41+f*170,x,y);rect(c,x-2,y-4,x+2,y+4,1,((int)(255*(1-f))<<24)|(CONFETTI[i%4]&0x00ffffff));c.restore();}}}
        c.restore();
    }
    // Quiet flat room: the pet and collected items are the only focal points.
    private void background(Canvas c,float t,float h,boolean study,boolean rest){
        rect(c,0,h-92,320,h,0,0xffece9e4);
        line(c,0,h-92,320,h-92,1,0xffe1ddd6);
        rect(c,22,24,91,111,12,0xffe2e8ef);rect(c,27,29,86,106,8,0xfffdfefe);
        rect(c,32,34,81,101,5,0xffdce8f4);line(c,56,34,56,101,3,0xfffdfefe);line(c,32,68,81,68,3,0xfffdfefe);
        oval(c,53,h-62,267,h-15,0xffdbe4f0);
        if(store.equipped("frame")){c.save();c.translate(232,25);drawItem(c,"frame",53);c.restore();}
        if(store.equipped("shelf")){c.save();c.translate(239,h-170);drawItem(c,"shelf",66);c.restore();}
        if(store.equipped("lamp")){c.save();c.translate(246,h-225);drawItem(c,"lamp",52);c.restore();}
        if(store.equipped("bed")){c.save();c.translate(83,h-130);drawItem(c,"bed",155);c.restore();}

    }
    private static final int OUTLINE=0xff27282b, PAPER=0xfffffefd, CAT=0xffd7d9dd;
    private void ink(Canvas c,int fill){color(fill);c.drawPath(path,p);color(OUTLINE);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(3.5f);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);}
    private void stroke(Canvas c,float width){color(OUTLINE);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);}
    private void outlinedOval(Canvas c,float l,float t,float rr,float b,int fill){oval(c,l,t,rr,b,fill);color(OUTLINE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawOval(l,t,rr,b,p);p.setStyle(Paint.Style.FILL);}
    private void character(Canvas c,float t,boolean study,boolean rest,boolean happy,float focus){
        boolean cat=species.equals("cat");int coat=cat?CAT:PAPER;
        float breath=sin(t*1.5f)*.85f, wag=sin(t*(happy?5f:1.2f))*(happy?13:3);
        float phase=(t+1.1f)%5.4f;boolean closed=rest||happy||(!thumbnail&&phase>5.18f&&phase<5.36f);
        oval(c,-71,-5,71,9,0x140f172a);
        // Tail is an independently rigged silhouette.
        c.save();c.rotate(wag,42,-26);path.reset();path.moveTo(40,-25);
        if(cat){path.cubicTo(65,-27,76,-48,68,-58);path.cubicTo(61,-69,49,-59,54,-50);path.cubicTo(59,-39,49,-36,40,-39);}
        else {path.cubicTo(62,-19,80,-32,75,-43);path.cubicTo(71,-49,65,-44,61,-38);path.cubicTo(55,-33,47,-39,40,-38);}
        path.close();ink(c,coat);c.restore();
        // Compact body, softly irregular curves rather than circles pasted together.
        path.reset();path.moveTo(-32,-67);path.cubicTo(-47,-50,-58,-21,-47,-7);path.cubicTo(-38,5,-15,3,-4,1);path.cubicTo(12,4,44,5,49,-11);path.cubicTo(55,-29,39,-55,29,-67);path.close();ink(c,coat);
        if(thrown>=0){
            for(int side:SIDES){
                float paw=side*fetch.stride*10;
                outlinedOval(c,side*19-10,-18+paw,side*19+10,5+paw,coat);
            }
        }else{
        path.reset();path.moveTo(-15,-24);path.cubicTo(-17,-9,-13,1,-5,1);path.cubicTo(2,1,4,-8,4,-16);stroke(c,3.2f);
        path.reset();path.moveTo(22,-22);path.cubicTo(22,-6,17,1,10,1);stroke(c,3.2f);
        }
        if(!thumbnail&&store.equipped("bandana")){path.reset();path.moveTo(-29,-63);path.lineTo(29,-63);path.lineTo(5,-37);path.close();ink(c,0xffa6c4f1);}
        else if(!thumbnail&&store.equipped("collar")){rect(c,-28,-60,28,-51,4,0xff8eb3eb);outlinedOval(c,-6,-53,6,-41,0xfff4d38c);}
        c.save();c.translate(0,(thrown>=0?fetch.dip*26:breath)+2.4f*FocusMotion.open(focus)+3f*FocusMotion.pose(focus));
        c.rotate(-3.2f*FocusMotion.pose(focus),0,-65);
        if(cat){
            path.reset();path.moveTo(-49,-111);path.cubicTo(-52,-124,-57,-146,-53,-151);path.cubicTo(-49,-154,-23,-143,-15,-139);path.cubicTo(0,-142,12,-141,22,-138);path.cubicTo(35,-145,49,-153,55,-150);path.cubicTo(59,-146,51,-122,49,-114);path.cubicTo(62,-101,59,-80,48,-70);path.cubicTo(29,-54,-25,-51,-47,-68);path.cubicTo(-61,-78,-62,-98,-49,-111);path.close();ink(c,coat);
            // Two deliberately simple tall oval eyes and a tiny mouth.
            if(closed){smile(c,-23,-105,19,OUTLINE);smile(c,23,-105,19,OUTLINE);}else{outlinedOval(c,-35,-119,-12,-91,PAPER);outlinedOval(c,12,-119,35,-91,PAPER);oval(c,-28,-118,-16,-92,OUTLINE);oval(c,16,-118,28,-92,OUTLINE);}
            path.reset();path.moveTo(-5,-78);path.lineTo(0,-83);path.lineTo(5,-78);stroke(c,2.8f);
            line(c,-43,-86,-53,-89,2,OUTLINE);line(c,-44,-80,-54,-79,2,OUTLINE);line(c,43,-86,53,-89,2,OUTLINE);line(c,44,-80,54,-79,2,OUTLINE);
        }else{
            // Rounded head, short floppy ears; one continuous outline.
            path.reset();path.moveTo(-37,-132);path.cubicTo(-18,-147,15,-145,34,-137);path.cubicTo(52,-145,72,-131,70,-116);path.cubicTo(68,-103,56,-103,48,-110);path.cubicTo(53,-95,56,-80,46,-69);path.cubicTo(33,-54,-27,-53,-43,-66);path.cubicTo(-56,-77,-54,-94,-51,-109);path.cubicTo(-65,-102,-75,-111,-71,-124);path.cubicTo(-67,-136,-48,-143,-37,-132);path.close();ink(c,coat);
            if(closed){smile(c,-22,-104,13,OUTLINE);smile(c,22,-104,13,OUTLINE);}else{oval(c,-27,-109,-18,-98,OUTLINE);oval(c,18,-109,27,-98,OUTLINE);}
            oval(c,-3.5f,-82,3.5f,-77,OUTLINE);path.reset();path.moveTo(-9,-73);path.cubicTo(-5,-68,-1,-70,0,-73);path.cubicTo(3,-69,7,-70,10,-73);stroke(c,2.7f);
        }
        if(!thumbnail&&store.equipped("cap")){path.reset();path.moveTo(-32,-137);path.cubicTo(-27,-163,22,-162,33,-139);path.cubicTo(19,-133,-11,-131,-32,-137);path.close();ink(c,0xff9dbcf0);oval(c,-35,-140,45,-133,0xff638dcc);}
        c.restore();
        if(focus>.14f){
            float elapsed=focusStart==0?t:Math.max(0,(SystemClock.uptimeMillis()-focusStart)/1000f-1.2f);
            book(c,elapsed,focus);
        }else if(rest){path.reset();path.addRoundRect(-33,-17,33,2,7,7,Path.Direction.CW);ink(c,0xffdce6f5);}
    }
    private void spark(Canvas c,float x,float y,float size,float opacity){
        if(size<.1f)return;
        shape(c,((int)(210*opacity)<<24)|0x007eacf0,x,y-size,x+size*.27f,y-size*.27f,x+size,y,x+size*.27f,y+size*.27f,x,y+size,x-size*.27f,y+size*.27f,x-size,y,x-size*.27f,y-size*.27f);
    }
    private void book(Canvas c,float t,float focus){
        float reveal=FocusMotion.reveal(focus), open=FocusMotion.open(focus);
        if(reveal<=0)return;
        // Rise into the paws, then unfold around the central spine.
        if(reveal<.999f)c.saveLayerAlpha(-90,-65,90,45,Math.round(255*reveal));else c.save();
        c.translate(-17*(1-open),23*(1-reveal)-2.8f*(1-FocusMotion.settle(focus))*open);
        float scale=.76f+.24f*reveal;c.scale(scale,scale,0,3);
        c.rotate(-7*(1-open)*reveal,0,0);
        int coat=species.equals("cat")?CAT:PAPER;
        // Right-hand paper remains anchored; its outer edge widens as the cover opens.
        float right=35+18*open;
        path.reset();path.moveTo(0,-19);path.cubicTo(right*.23f,-25,right*.64f,-31,right,-27);path.lineTo(right-4,1);path.cubicTo(right*.49f,-3,12,1,0,7);path.close();ink(c,0xfffdfcf7);
        for(int i=0;i<2;i++)line(c,8,-14+i*7,right-12,-20+i*7,1.4f,0xffb6bac3);
        // A rigid cover sweeps from right to left, foreshortened at the midpoint.
        float edge=(35+18*open)*(float)Math.cos(Math.PI*open);
        if(open<.5f){
            float lift=14*sin(open*(float)Math.PI);
            path.reset();path.moveTo(0,-20);path.cubicTo(edge*.28f,-24-lift*.45f,edge*.66f,-31-lift,edge,-27-lift);path.lineTo(edge*.91f,1-lift);path.cubicTo(edge*.48f,-3-lift*.65f,edge*.22f,1,0,7);path.close();ink(c,0xffb8d0f0);
            if(edge>13)line(c,edge*.25f,-17-lift*.5f,edge*.73f,-20-lift*.76f,1.6f,0xff789ac6);
        }else{
            float lift=14*sin(open*(float)Math.PI);
            path.reset();path.moveTo(edge,-27-lift);path.cubicTo(edge*.57f,-32-lift*.65f,edge*.19f,-24,0,-19);path.lineTo(0,7);path.cubicTo(edge*.23f,1,edge*.49f,-3-lift*.5f,edge*.92f,1-lift);path.close();ink(c,0xfffdfcf7);
            if(open>.67f)for(int i=0;i<2;i++)line(c,edge*.78f,-20-lift*.76f+i*7,edge*.23f,-15+i*7,1.4f,0xffb6bac3);
        }
        line(c,0,-19,0,6,2.2f,OUTLINE);
        // At rest, a soft page turn every 13 seconds; no time or reward dependency.
        float page=t%13f;
        if(open>.999f&&page>11.9f&&!reduced){float v=FocusMotion.ease((page-11.9f)/1.1f);float e=45*(float)Math.cos(v*Math.PI);float lift=13*sin(v*(float)Math.PI);path.reset();path.moveTo(0,-19);path.cubicTo(e*.25f,-24-lift*.3f,e*.68f,-31-lift,e,-27-lift);path.lineTo(e*.92f,1-lift*.6f);path.cubicTo(e*.49f,-3-lift*.4f,e*.24f,1,0,6);path.close();ink(c,0xfffdfcf7);}
        // Paws track the unfolding cover, then settle on the two page edges.
        float leftX=7-42*open,rightX=27+8*open;
        float pawLift=3*sin(open*(float)Math.PI);
        outlinedOval(c,leftX-8,-34-pawLift,leftX+8,-21-pawLift,coat);
        outlinedOval(c,rightX-8,-34,rightX+8,-21,coat);
        c.restore();
    }
    private void heart(Canvas c,float x,float y,float size,int col){color(col);path.reset();path.moveTo(x,y+size);path.cubicTo(x-size*2,y-size*.2f,x-size*.6f,y-size*1.8f,x,y-size*.6f);path.cubicTo(x+size*.6f,y-size*1.8f,x+size*2,y-size*.2f,x,y+size);c.drawPath(path,p);}
    /** The shop uses the exact same vector assets as the room. */
    private void ballArt(Canvas c){gradOval(c,13,13,87,87,0xfffffcf4,0xffe7d4c0);color(0xffd88785);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawArc(1,17,65,84,-65,132,false,p);c.drawArc(35,17,99,84,115,132,false,p);p.setStyle(Paint.Style.FILL);}
    void drawItem(Canvas c,String key,float size){c.save();c.scale(size/100f,size/100f);oval(c,9,82,91,94,0x188393a4);switch(key){
        case "cap":curve(c,0xff6096d3,12,64,12,7,75,7,84,61,59,72,33,75,12,64);oval(c,10,58,98,77,0xff407ebc);circle(c,51,43,8,0xfffff6e7);for(int i=0;i<3;i++)circle(c,42+i*8,34,3.7f,0xfffff6e7);break;
        case "bandana":shape(c,0xff6b9ed4,9,27,91,27,50,87);curve(c,0xff4a82be,9,27,25,41,72,41,91,27,73,17,29,17,9,27);circle(c,50,54,8,0xfffff6e7);for(int i=0;i<3;i++)circle(c,42+i*8,45,3.7f,0xfffff6e7);break;
        case "bed":gradOval(c,4,27,96,91,0xff9dbce0,0xff628fbd);gradOval(c,13,28,87,72,0xfffff3e4,0xffe8c6a1);oval(c,25,38,75,66,0xfffff7e9);curve(c,0xff7ba5d4,6,59,28,81,73,81,94,59,97,92,4,95,6,59);break;
        case "lamp":line(c,50,43,50,85,5,0xffc2a07e);oval(c,24,82,76,92,0xffc8a383);shape(c,0xffffe6b3,30,9,70,9,87,50,13,50);oval(c,13,45,87,55,0xfffff1d0);break;
        case "shelf":rect(c,13,8,87,92,6,0xffc99d77);rect(c,20,15,80,84,3,0xffffebd0);rect(c,18,48,82,53,2,0xffc99d77);for(int i=0;i<5;i++)rect(c,24+i*10,23+(i%2)*7,31+i*10,48,2,BOOK_COLORS[i]);rect(c,27,63,73,82,4,0xffe3bc96);circle(c,50,72,3,0xffba9270);break;
        case "frame":rect(c,12,10,88,86,9,0xffd0a37c);rect(c,19,17,81,79,5,0xfffff7e9);oval(c,38,46,62,66,0xffcba27e);for(int i=0;i<4;i++)circle(c,32+i*12,34+(i==0||i==3?5:0),6,0xffcba27e);break;
        case "ball":ballArt(c);break;
        case "collar":oval(c,6,27,94,68,0xff6895c9);oval(c,14,27,86,54,0xffd9e7f4);rect(c,6,42,94,61,12,0xff6895c9);circle(c,50,67,15,0xffeec27c);circle(c,50,67,9,0xffffe3a6);break;
    }c.restore();}
}
