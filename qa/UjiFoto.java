import java.io.File;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import cv.offcash.pos.util.Bidang;
import cv.offcash.pos.util.BingkaiProduk;

/** Uji offline terhadap tangkapan layar pemilik 922 x 2048. Tidak menyimpan gambar. */
class UjiFoto {
    public static void main(String[] args) throws Exception {
        var gambar = ImageIO.read(new File(args[0]));
        if (gambar.getWidth()!=922 || gambar.getHeight()!=2048) throw new IllegalArgumentException("Dimensi");
        var pembaca = new BingkaiProduk(false);
        int W=840, H=1412;
        for (int n=0;n<4;n++) for (int redup=0;redup<2;redup++) {
            int w=n%2==0?W:H, h=n%2==0?H:W, stride=w*2+64;
            byte[] data=new byte[stride*(h+24)];
            for (int y=0;y<H;y++) for (int x=0;x<W;x++) {
                int rgb=gambar.getRGB(x+41,y+286);
                int l=((rgb>>16&255)+2*(rgb>>8&255)+(rgb&255))/4;
                int u=switch(n){case 1->H-1-y;case 2->W-1-x;case 3->y;default->x;};
                int v=switch(n){case 1->x;case 2->H-1-y;case 3->W-1-x;default->y;};
                data[(v+12)*stride+(u+10)*2]=(byte)(redup==0?l:20+l/4);
            }
            String kode=pembaca.baca(ByteBuffer.wrap(data),stride,2,new Bidang(10,12,w,h),(360-90*n)%360);
            System.out.println(n*90+" / "+redup+" = "+kode);
            if (!"8997225843067".equals(kode)) throw new AssertionError();
        }
    }
}
