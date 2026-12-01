package com.aurevix.fashionpos;

import android.database.Cursor;
import android.graphics.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** One receipt model for direct ESC/POS printing, preview and sharing. */
final class ReceiptLayout {
    final int cols;
    final List<String> lines=new ArrayList<>();
    final Set<Integer> bold=new HashSet<>(), centered=new HashSet<>();
    ReceiptLayout(int cols){this.cols=cols;}
    static String clean(String s){return s==null?"":s.replaceAll("[\\p{Cntrl}]"," ").trim();}
    static String repeat(char c,int n){char[] a=new char[n];Arrays.fill(a,c);return new String(a);}
    void add(String s){lines.add(s);}
    void rule(){add(repeat('-',cols));}
    void wrap(String text,boolean center,boolean strong){String t=clean(text);while(!t.isEmpty()){int n=Math.min(cols,t.length());if(n<t.length()){int sp=t.lastIndexOf(' ',n);if(sp>0)n=sp;}if(center)centered.add(lines.size());if(strong)bold.add(lines.size());add(t.substring(0,n).trim());t=t.substring(n).trim();}}
    void pair(String a,String b){a=clean(a);b=clean(b);if(a.length()+b.length()+1>cols){wrap(a,false,false);if(b.length()>cols)wrap(b,false,false);else add(repeat(' ',cols-b.length())+b);}else add(a+repeat(' ',cols-a.length()-b.length())+b);}
    static ReceiptLayout read(PosDb db,long id,int cols){ReceiptLayout r=new ReceiptLayout(cols);String created;long total,cash,card,tender;boolean hasDetails;
        try(Cursor c=db.q("SELECT s.created,s.total,s.cash,s.card,d.tender FROM sales s LEFT JOIN receipt_details d ON d.sale=s.id WHERE s.id=?",String.valueOf(id))){if(!c.moveToFirst())throw new IllegalArgumentException("Receipt not found");created=c.getString(0);total=c.getLong(1);cash=c.getLong(2);card=c.getLong(3);hasDetails=!c.isNull(4);tender=hasDetails?c.getLong(4):cash;}
        r.wrap(db.setting("shop","Aurevix Fashion POS"),true,true);for(String contact:db.setting("contact","").split("\\r?\\n"))r.wrap(contact,true,false);r.rule();r.pair("Bill No",String.format(Locale.US,"%08d",id));if(created.length()>=19){r.wrap(created.substring(0,10)+" "+created.substring(11,19),false,false);}else r.wrap(created,false,false);r.rule();r.bold.add(r.lines.size());r.pair("Item / Qty x Rate","Amount");long qty=0;
        try(Cursor c=db.q("SELECT name,qty,price FROM lines WHERE sale=? ORDER BY product",String.valueOf(id))){while(c.moveToNext()){int q=c.getInt(1);long p=c.getLong(2);qty+=q;String name=clean(c.getString(0)), rate=q+" x "+PosDb.display(p), amount=PosDb.display(p*q);String combined=name+" "+rate;if(combined.length()+amount.length()+1<=cols)r.pair(combined,amount);else{r.wrap(name,false,false);r.pair(rate,amount);}}}
        r.rule();r.pair("Total items",String.valueOf(qty));r.bold.add(r.lines.size());r.pair("TOTAL Rs.",PosDb.display(total));if(cash>0&&card>0)r.pair("Cash payment",PosDb.display(cash));else if(cash>0)r.add("Payment: Cash");if(card>0)r.pair("Card payment",PosDb.display(card));if(cash>0&&hasDetails){r.pair("Cash received",PosDb.display(tender));r.bold.add(r.lines.size());r.pair("Balance",PosDb.display(tender-cash));}r.rule();r.wrap("Thank you for shopping!",true,true);r.wrap("Powered by Aurevix Solutions",true,false);return r;
    }
    String plain(){StringBuilder b=new StringBuilder();for(int i=0;i<lines.size();i++){String t=lines.get(i);if(centered.contains(i))b.append(repeat(' ',Math.max(0,(cols-t.length())/2)));b.append(t).append('\n');}return b.toString();}
    byte[] escpos(String logo,int dots,byte[] kick)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();b.write(new byte[]{27,64,27,77,0,29,33,0,27,51,24});if(!logo.isEmpty()){try{byte[] raw=PosDb.un64(logo);BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=2;Bitmap im=BitmapFactory.decodeByteArray(raw,0,raw.length,o);if(im!=null){int w=Math.max(1,Math.min(dots/2,im.getWidth()));int h=Math.max(1,Math.min(96,Math.round(im.getHeight()*(w/(float)im.getWidth()))));w=Math.max(1,Math.min(w,Math.round(im.getWidth()*(h/(float)im.getHeight()))));Bitmap scaled=Bitmap.createScaledBitmap(im,w,h,true);int stride=(dots+7)/8;byte[] raster=new byte[stride*h];int offset=(dots-w)/2;for(int y=0;y<h;y++)for(int x=0;x<w;x++){int c=scaled.getPixel(x,y);int alpha=Color.alpha(c);int lum=(Color.red(c)*299+Color.green(c)*587+Color.blue(c)*114)/1000;lum=(lum*alpha+255*(255-alpha))/255;if(lum<160){int xx=x+offset;raster[y*stride+xx/8]|=(byte)(128>>(xx%8));}}b.write(new byte[]{29,118,48,0,(byte)stride,(byte)(stride>>8),(byte)h,(byte)(h>>8)});b.write(raster);if(scaled!=im)scaled.recycle();im.recycle();}}catch(RuntimeException ignored){/* Invalid optional logo: print text receipt. */}}
        for(int i=0;i<lines.size();i++){b.write(new byte[]{27,97,(byte)(centered.contains(i)?1:0),27,69,(byte)(bold.contains(i)?1:0)});b.write(lines.get(i).getBytes(StandardCharsets.US_ASCII));b.write(10);}b.write(new byte[]{27,69,0,27,97,0,27,50,10,10});if(kick!=null)b.write(kick);return b.toByteArray();}
}
