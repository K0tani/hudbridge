package local.hudbridge;
import java.io.*; import java.nio.file.*; import java.util.*; import java.awt.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
public class K {
  static int[] px(BufferedImage i){ return i.getRGB(0,0,i.getWidth(),i.getHeight(),null,0,i.getWidth()); }
  static BufferedImage scale(BufferedImage i,int n,int sh){ BufferedImage o=new BufferedImage(n,n,1); Graphics2D g=o.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0,0,n,n); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(i,sh,sh,n,n,null); return o; }
  public static void main(String[] a) throws Exception {
    java.util.List<String> n=Files.readAllLines(Path.of("test/icons/names.txt")); StringBuilder s=new StringBuilder(); BufferedImage[] im=new BufferedImage[n.size()];
    for(int i=0;i<im.length;i++){ im[i]=ImageIO.read(new File(String.format("test/icons/%02d.png",i))); float[] g=Known.grid(px(im[i]),im[i].getWidth(),im[i].getHeight()); byte[] b=new byte[g.length]; for(int j=0;j<b.length;j++) b[j]=(byte)Math.round(g[j]); s.append(n.get(i)).append(';').append(Base64.getEncoder().encodeToString(b)).append('\n'); }
    Files.writeString(Path.of("app/src/main/assets/icons.txt"),s);
    Known k=Known.read(new BufferedReader(new StringReader(s.toString()))); int bad=0; double lo=1;
    for(int i=0;i<im.length;i++) for(int z:new int[]{120,342}) for(int sh:new int[]{0,z/60}){ BufferedImage q=scale(im[i],z,sh);
      int[] p=px(q); for(int j=0;j<p.length;j++){ int r=0; for(int c=0;c<24;c+=8){ int v=p[j]>>c&255; r|=Math.max(0,Math.min(255,(v-22)*2+0))<<c; } p[j]=r; } // яркий, не приглушённый
      String l=k.find(p,z,z); lo=Math.min(lo,k.best); if(!n.get(i).equals(l)){ bad++; System.out.println("не узнан: "+n.get(i)+" -> "+l+" "+k.best+" z"+z+" sh"+sh); } }
    System.out.println("значков "+k.size()+", ошибок "+bad+", худшее сходство "+lo);
    BufferedImage h=ImageIO.read(new File(a[0])); double f=h.getWidth()/1440.0; int w=(int)Math.round(342*f); BufferedImage c=h.getSubimage((int)Math.round(22*f),(int)Math.round(633*f),w,w); String l=k.find(px(c),w,w); System.out.println("настоящее предупреждение: "+l+" "+k.best); if(!"Камера".equals(l)) bad++;
    c=h.getSubimage((int)Math.round(379*f),(int)Math.round(633*f),w,w); l=k.find(px(c),w,w); System.out.println("знак 100: "+l+" "+k.best); if(l!=null) bad++;
    BufferedImage m=ImageIO.read(new File(a[1])); f=m.getWidth()/1440.0; for(int[] r:new int[][]{{687,1218+0,79},{694,1189,69}}){}
    c=m.getSubimage(558,958,55,55); l=k.find(px(c),55,55); System.out.println("маркер с карты: "+l+" "+k.best);
    c=m.getSubimage(600,300,200,200); l=k.find(px(c),200,200); System.out.println("кусок карты: "+l+" "+k.best); if(l!=null) bad++;
    if(bad>0) throw new AssertionError(bad);
  }
}
