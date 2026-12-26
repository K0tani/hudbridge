package local.hudbridge;
import java.nio.file.*; import java.util.*; import java.util.regex.*; import java.awt.image.BufferedImage; import java.awt.*; import javax.imageio.ImageIO;
public class T {
  static void eq(Object a, Object b) { if (!Objects.equals(a, b)) throw new AssertionError(a + " != " + b); }
  static String print(BufferedImage i) { int w=i.getWidth(),h=i.getHeight(); return Icon.print(i.getRGB(0,0,w,h,null,0,w), w, h); }
  static BufferedImage scale(BufferedImage i, int n) { BufferedImage o=new BufferedImage(n,n,1); Graphics2D g=o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(i,0,0,n,n,null); return o; }
  public static void main(String[] a) throws Exception {
    eq(Alert.metres("320 метров"),320); eq(Alert.metres("3 метра"),3); eq(Alert.metres("1,2 км"),1200); eq(Alert.metres("1\u00a0200 м"),1200);
    eq(Alert.metres("Ожидание"),-1); eq(Alert.metres(null),-1); eq(Alert.limit(" 100 "),100); eq(Alert.limit(""),0); eq(Alert.limit("999"),0);
    eq(new Alert('A',60,320).wire(7,"Кам;ера\n"),"HB1;7;A;60;320;Кам ера\n"); eq(new Alert('N',0,-1).wire(8,"x"),"HB1;8;N;0;-1;\n");
    Alert x=new Alert('A',60,300); eq(Alert.isNew(x,new Alert('A',60,310)),false); eq(Alert.isNew(x,new Alert('A',60,120)),false); eq(Alert.isNew(new Alert('A',60,20),new Alert('A',60,280)),true); eq(Alert.isNew(x,new Alert('A',40,290)),true); eq(Alert.isNew(x,new Alert('A',0,290)),false); eq(Alert.isNew(new Alert('N',0,-1),x),true); eq(Alert.isNew(new Alert('A',0,-1),x),false);
    Matcher m = Pattern.compile("text=\"([^\"]*)\" resource-id=\"[^\"]*distance_txt").matcher(Files.readString(Path.of(a[0])));
    java.util.List<Integer> d = new ArrayList<>(); while (m.find()) d.add(Alert.metres(m.group(1)));
    System.out.println("журнал: " + d); eq(d, java.util.List.of(320,197,3,81,316));
    // значок из hud1.png и знак лимита рядом: разные; тот же значок другого размера - тот же
    BufferedImage s = ImageIO.read(new java.io.File(a[1])); double k = s.getWidth()/1440.0; int n=(int)(342*k), y=(int)(633*k);
    BufferedImage c = s.getSubimage((int)(22*k),y,n,n), l = s.getSubimage((int)(379*k),y,n,n);
    String pc = print(c), pl = print(l);
    int same = 0; for (int z : new int[]{120,200,264,342,500}) same = Math.max(same, Icon.distance(pc, print(scale(c,z))));
    BufferedImage sh = s.getSubimage((int)(22*k)+2,y+2,n,n); 
    System.out.println("тот же значок, другой размер: " + same + "; сдвиг 2 px: " + Icon.distance(pc, print(sh)) + "; другой знак: " + Icon.distance(pc, pl) + "; порог " + Icon.SAME);
    if (same > Icon.SAME || Icon.distance(pc, pl) <= Icon.SAME) throw new AssertionError(); eq(Icon.find(pc, java.util.List.of(pl)), null); eq(Icon.find(print(scale(c,200)), java.util.List.of(pl,pc)), pc);
    String[] sym={"A","Б","!","X"}; String[] pr=new String[5]; pr[4]=pc;
    for(int i=0;i<4;i++){ BufferedImage q=new BufferedImage(n,n,1); Graphics2D g=q.createGraphics(); g.drawImage(c,0,0,null); int in=n*14/100; g.setColor(Color.WHITE); g.fillRect(in,in,n-2*in,n-2*in); g.setColor(Color.BLACK); g.setFont(new Font("SansSerif",Font.BOLD,n/2)); g.drawString(sym[i],n*35/100,n*68/100); pr[i]=print(q);}
    int min=999; for(int i=0;i<5;i++) for(int j=0;j<i;j++) min=Math.min(min,Icon.distance(pr[i],pr[j])); System.out.println("разные рисунки в одной рамке, самое малое отличие: "+min); if(min<=Icon.SAME) throw new AssertionError();
    System.out.println("тесты прошли");
  }
}
