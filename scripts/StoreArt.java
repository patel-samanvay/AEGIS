import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

// Vector paths are shared visually with the project's own Android mark.
class StoreArt {
    static Color navy=new Color(0x0D2131), mint=new Color(0x46E5CC), ice=new Color(0xA5F4FF);
    static void mark(Graphics2D g,int x,int y,int size) {
        var c=(Graphics2D)g.create();
        c.translate(x,y);
        c.scale(size/108.,size/108.);
        var p=new Path2D.Double(Path2D.WIND_EVEN_ODD);
        p.moveTo(54,16);p.lineTo(86,28);p.lineTo(86,51);p.quadTo(85,76,54,93);
        p.quadTo(23,76,22,51);p.lineTo(22,28);p.closePath();
        p.moveTo(54,24);p.lineTo(30,34);p.lineTo(30,51);p.quadTo(31,71,54,84);
        p.quadTo(77,71,78,51);p.lineTo(78,34);p.closePath();
        c.setColor(mint);c.fill(p);
        c.setColor(ice);
        c.fillPolygon(new int[]{35,51,57,73,64,54,44},new int[]{66,35,35,66,66,46,66},7);
        c.fillPolygon(new int[]{50,54,58,54},new int[]{64,56,64,69},4);
        c.dispose();
    }
    static void art(boolean banner)throws Exception {
        int w=banner?1024:512,h=banner?500:512;
        var b=new BufferedImage(w,h,banner?BufferedImage.TYPE_INT_RGB:BufferedImage.TYPE_INT_ARGB);
        var g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(navy);g.fillRect(0,0,w,h);
        if(banner) {
            g.setPaint(new GradientPaint(40,0,new Color(0x091521),970,440,new Color(0x10363F)));
            g.fillRect(0,0,w,h);
            g.setStroke(new BasicStroke(1.4f));
            for(int r:new int[]{160,190,228,270,318}) {
                g.setColor(new Color(0x24505A));g.drawOval(773-r,250-r,r*2,r*2);
            }
            g.setStroke(new BasicStroke(3f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.setColor(mint);g.drawArc(583,60,380,380,40,58);
            g.setColor(ice);g.drawArc(613,90,320,320,204,36);
            mark(g,582,59,382);
            g.setColor(Color.WHITE);g.setFont(new Font("Segoe UI",Font.BOLD,116));g.drawString("AEGIS",94,253);
            g.setFont(new Font("Segoe UI",Font.PLAIN,34));g.setColor(ice);
            g.drawString("Offline Android security",100,316);
        } else mark(g,0,0,512);
        g.dispose();
        ImageIO.write(b,"png",new File("play/"+(banner?"feature-1024x500":"icon-512")+".png"));
    }
    public static void main(String[] args)throws Exception {art(false);art(true);}
}
