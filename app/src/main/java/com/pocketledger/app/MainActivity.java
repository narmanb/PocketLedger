package com.pocketledger.app;

import android.app.*;
import android.os.*;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import org.json.*;
import java.math.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int INK=0xffecf5f1, MUTED=0xffa2b4b0, BG=0xff101919,
            CARD=0xff192525, LINE=0xff314343, MINT=0xffb5f5cf, PEACH=0xffffc6aa,
            DARK=0xff13241d;
    final String[] types={"Owed to me","I owe others","Income","Expense","Money received","Money paid"};
    JSONArray data=new JSONArray();
    LinearLayout body;
    String tab="Home";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        if (state!=null) tab=state.getString("tab","Home");
        try { data=new JSONArray(getPreferences(0).getString("records","[]")); } catch (JSONException ignored) {}
        show();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("tab",tab); super.onSaveInstanceState(state);
    }
    void save(){getPreferences(0).edit().putString("records",data.toString()).apply();show();}
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable surface(int fill,int radius,int stroke) {
        GradientDrawable d=new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(dp(radius)); if(stroke!=0)d.setStroke(dp(1),stroke);
        return d;
    }
    TextView text(String value,int size,int color,boolean strong) {
        TextView v=new TextView(this);
        v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setTypeface(Typeface.create(strong?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        return v;
    }
    Button action(String title, int fill, int color, int radius, Runnable run) {
        Button b=new Button(this);
        b.setText(title); b.setTextColor(color); b.setTextSize(14); b.setAllCaps(false);
        b.setLetterSpacing(0); b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48));
        b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(dp(8),dp(7),dp(8),dp(7));
        b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33b5f5cf),surface(fill,radius,0),surface(0xffffffff,radius,0)));
        b.setOnClickListener(v->run.run());
        return b;
    }
    LinearLayout column() {
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(top); parent.addView(child,p);
    }
    void weighted(LinearLayout row,View v,int left) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        p.leftMargin=dp(left); row.addView(v,p);
    }
    void fitSystemBars(View root) {
        root.setOnApplyWindowInsetsListener((view,insets)->{
            int left,top,right,bottom;
            if (Build.VERSION.SDK_INT>=30) {
                Insets safe=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                left=safe.left; top=safe.top; right=safe.right; bottom=safe.bottom;
            } else {
                left=insets.getSystemWindowInsetLeft(); top=insets.getSystemWindowInsetTop();
                right=insets.getSystemWindowInsetRight(); bottom=insets.getSystemWindowInsetBottom();
            }
            view.setPadding(dp(18) + left, dp(12) + top, dp(18) + right, dp(12) + bottom);
            return insets;
        });
    }
    String money(long n){return String.format(Locale.US,"$%,.2f",BigDecimal.valueOf(n,2));}
    long cents(String s){return new BigDecimal(s.trim()).movePointRight(2).longValueExact();}
    void show() {
        LinearLayout shell=column();
        shell.setBackgroundColor(BG);
        fitSystemBars(shell);
        setContentView(shell);
        shell.requestApplyInsets();

        TextView kicker=text("PRIVATE  /  OFFLINE",11,MINT,true);
        kicker.setLetterSpacing(.15f);
        add(shell,kicker,0); add(shell,text("PocketLedger",30,INK,true),3);
        LinearLayout nav=new LinearLayout(this);
        nav.setPadding(dp(4),dp(4),dp(4),dp(4));
        nav.setBackground(surface(CARD,19,LINE));
        for(String item:new String[]{"Home","Debts","Activity"}) {
            boolean selected=tab.equals(item);
            Button b=action(item,selected?MINT:CARD,selected?DARK:MUTED,15,()->{tab=item;show();});
            b.setSelected(selected);
            weighted(nav,b,0);
        }
        add(shell,nav,12);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        body=column(); body.setPadding(0,0,0,dp(8));
        scroll.addView(body);
        shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        Button create=action("+  Add entry",MINT,DARK,16,()->edit(-1));
        create.setMinHeight(dp(56)); create.setTextSize(16);
        add(shell,create,8);

        long[] sums=new long[6]; int[] unknown=new int[6];
        for(int i=0;i<data.length();i++){
            JSONObject o=data.optJSONObject(i); if(o==null)continue;
            int t=o.optInt("type",-1); if(t<0||t>=types.length)continue;
            if(o.isNull("amount"))unknown[t]++;else sums[t]+=o.optLong("amount");
        }
        if(!tab.equals("Activity")) {
            add(body,text("Open balances",20,INK,true),18);
            LinearLayout pair=new LinearLayout(this);
            weighted(pair,total(0,sums,unknown,MINT),0);
            weighted(pair,total(1,sums,unknown,PEACH),8);
            add(body,pair,8);
        }
        if(tab.equals("Home")) {
            LinearLayout pair=new LinearLayout(this);
            weighted(pair,total(2,sums,unknown,MINT),0);
            weighted(pair,total(3,sums,unknown,PEACH),8);
            add(body,pair,8);
            LinearLayout transfers=new LinearLayout(this);
            weighted(transfers,total(4,sums,unknown,MINT),0);
            weighted(transfers,total(5,sums,unknown,PEACH),8);
            add(body,transfers,8);
        }
        add(body,text(tab.equals("Debts")?"Open entries":tab.equals("Activity")?"Money activity":"Recent entries",20,INK,true),18);
        boolean empty=true;
        for(int i=data.length()-1;i>=0;i--){
            JSONObject o=data.optJSONObject(i); if(o==null)continue;
            int t=o.optInt("type",-1);
            if(t<0||t>=types.length||(tab.equals("Debts")&&t>1)||(tab.equals("Activity")&&t<2))continue;
            empty=false; add(body,entry(o,i,t),8);
        }
        if(empty) {
            LinearLayout card=panel();
            add(card,text(tab.equals("Debts")?"Nothing owed yet":"No entries here yet",17,INK,true),0);
            add(card,text("Tap Add entry to start tracking.",14,MUTED,false),5);
            add(body,card,8);
        }
    }
    LinearLayout panel() {
        LinearLayout p=column(); p.setPadding(dp(12),dp(11),dp(12),dp(11));
        p.setBackground(surface(CARD,16,LINE)); return p;
    }
    View total(int type,long[] sums,int[] unknown,int color) {
        LinearLayout p=panel();
        add(p,text(types[type],13,MUTED,true),0);
        add(p,text(money(sums[type]),21,color,true),3);
        if(unknown[type]>0) add(p,text("+ "+unknown[type]+" unknown",13,MUTED,false),2);
        return p;
    }
    View entry(JSONObject o,int i,int type) {
        LinearLayout p=panel();
        boolean incoming=type==0||type==2||type==4;
        add(p,text(types[type],12,incoming?MINT:PEACH,true),0);
        add(p,text(o.optString("name"),17,INK,true),4);
        add(p,text(o.isNull("amount")?"Amount unknown":money(o.optLong("amount")),16,incoming?MINT:PEACH,true),3);
        List<String> details=new ArrayList<>();
        for(String k:new String[]{"person","category","date"}) {
            String value=o.optString(k).trim(); if(!value.isEmpty())details.add(value);
        }
        if(!details.isEmpty()) add(p,text(String.join(" · ",details),13,MUTED,false),4);
        LinearLayout buttons=new LinearLayout(this);
        weighted(buttons,action("Edit",0xff273737,INK,12,()->edit(i)),0);
        if(type<2)weighted(buttons,action("Payment",0xff273d32,MINT,12,()->pay(i)),6);
        weighted(buttons,action("Delete",0xff332829,PEACH,12,()->new AlertDialog.Builder(this)
            .setMessage("Delete this entry?").setNegativeButton("Cancel",null)
            .setPositiveButton("Delete",(d,w)->{data.remove(i);save();}).show()),6);
        add(p,buttons,9);
        return p;
    }
EditText field(LinearLayout l,String hint,String value){EditText e=new EditText(this);e.setHint(hint);e.setText(value);l.addView(e);return e;}
void edit(int idx){JSONObject old=idx<0?new JSONObject():data.optJSONObject(idx);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,8,24,8);Spinner type=new Spinner(this);type.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,types));type.setSelection(old.optInt("type"));l.addView(type);EditText name=field(l,"Description",old.optString("name")),person=field(l,"Person (optional)",old.optString("person")),amount=field(l,"Amount or ?",old.isNull("amount")?"":BigDecimal.valueOf(old.optLong("amount"),2).toPlainString()),category=field(l,"Category (optional)",old.optString("category")),date=field(l,"Date (optional, YYYY-MM-DD)",old.optString("date"));ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog d=new AlertDialog.Builder(this).setTitle(idx<0?"New entry":"Edit entry").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.show();d.getButton(-1).setOnClickListener(v->{try{String n=name.getText().toString().trim(),a=amount.getText().toString().trim();if(n.isEmpty())throw new Exception();JSONObject o=new JSONObject();o.put("name",n);o.put("person",person.getText().toString());o.put("category",category.getText().toString());o.put("date",date.getText().toString());o.put("type",type.getSelectedItemPosition());if(a.isEmpty()||a.equals("?"))o.put("amount",JSONObject.NULL);else{long c=cents(a);if(c<=0)throw new Exception();o.put("amount",c);}if(idx<0)data.put(o);else data.put(idx,o);d.dismiss();save();}catch(Exception e){Toast.makeText(this,"Enter a description and positive amount or ?",0).show();}});}
void pay(int idx){JSONObject o=data.optJSONObject(idx);LinearLayout l=new LinearLayout(this);l.setOrientation(1);EditText a=field(l,"Payment amount",o.isNull("amount")?"":BigDecimal.valueOf(o.optLong("amount"),2).toPlainString());CheckBox full=new CheckBox(this);full.setText("Settle remaining debt");full.setChecked(true);l.addView(full);AlertDialog d=new AlertDialog.Builder(this).setTitle("Record payment").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.show();d.getButton(-1).setOnClickListener(v->{try{long c=cents(a.getText().toString());if(c<=0||(!o.isNull("amount")&&c>o.optLong("amount")))throw new Exception();JSONObject p=new JSONObject(o.toString());p.put("type",o.optInt("type")==0?4:5);p.put("amount",c);p.put("date",new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date()));if(!o.isNull("amount")){long rem=o.optLong("amount")-c;if(rem==0)data.remove(idx);else o.put("amount",rem);}else if(full.isChecked())data.remove(idx);data.put(p);d.dismiss();save();}catch(Exception e){Toast.makeText(this,"Enter a valid payment amount",0).show();}});}
}