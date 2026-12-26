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
    if (same > Icon.SAME || Icon.distance(pc, pl) <= Icon.SAME * 2) throw new AssertionError(); eq(Icon.find(pc, java.util.List.of(pl)), null); eq(Icon.find(print(scale(c,200)), java.util.List.of(pl,pc)), pc);
    System.out.println("тесты прошли");
  }
}
