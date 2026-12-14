package copies.vision;

import java.awt.Graphics2D ;
import java.awt.RenderingHints ;
import java.awt.image.BufferedImage ;

public final class OutilsImage
{
	private OutilsImage() {}
	
	public static int rouge(int rgb)
	{
		return (rgb >> 16) & 0xFF ;
	}
	
	public static int vert(int rgb)
	{
		return (rgb >> 8) & 0xFF ;
	}
	
	public static int bleu(int rgb)
	{
		return rgb & 0xFF ;
	}
	
	public static int gris(int rgb)
	{
		return (int) Math.round(0.299 * rouge(rgb) + 0.587 * vert(rgb) + 0.114 * bleu(rgb)) ;
	}
	
	 /** Convertir une image en matrice de gris */
	public static int[][] versMatriceGris(BufferedImage image)
	{
		int x, y, l, h ;
		l = image.getWidth() ;
		h = image.getHeight() ;
		int[][] m = new int[h][l] ;
		for (y = 0 ; y < h ; y++)
		{
			for (x = 0 ; x < l ; x++)
			{
				m[y][x] = gris(image.getRGB(x, y)) ;
			}
		}
		return (m) ;
	}
	
	/** Pour déboguer: reconstruit une image visible à partir d'une matrice de gris */
	public static BufferedImage depuisMatrice(int[][] m)
	{
		int h, l, x, y ;
		h = m.length ;
		l = m[0].length ;
		BufferedImage image = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB) ;
		for ( y = 0 ; y < h ; y++)
		{
			for (x = 0 ; x < l ; x++)
			{
				int g = Math.max(0, Math.min(255, m[y][x])) ;
				image.setRGB(x, y, (g << 16) | (g << 8) | g);
			}
		}
		return (image) ;
	}
	
	/** Reduit l'image à la largeur voulue */
	public static BufferedImage redimensionner(BufferedImage src, int largeur)
	{
		int hauteur = 0 ;
		hauteur = (int) Math.round(src.getHeight() * (largeur / (double) src.getWidth())) ;
		BufferedImage out = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = out.createGraphics() ;
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR) ;
		g.drawImage(src, 0, 0, largeur, hauteur, null) ;
		g.dispose() ;
		return (out) ;
	}
	
	/** Luminosité moyenne de la matrice */
	public static double moyenne(int[][] m)
	{
		long somme = 0 ;
		for (int[] ligne : m)
		{
			for (int v : ligne)
			{
				somme += v ;
			}
		}
		return (somme / (double) (m.length * m[0].length)) ;
	}
	
	/** Réduit une matrice de gris à la largeur voulue en faisant la MOYENNE des pixels */
	public static int[][] reduireParMoyenne(int[][] m, int largeurCible)
	{
        int h, l, nh, x, y, x0, x1, y0, y1, xx, yy, n ;
        long somme ;
        double f ;
        h = m.length;
        l = m[0].length;
        if (largeurCible >= l)
        {
        	return m;
        }

        f = l / (double) largeurCible;          // facteur de réduction
        nh = Math.max(1, (int) Math.round(h / f));
        int[][] out = new int[nh][largeurCible];

        for (y = 0; y < nh; y++)
        {
            y0 = (int) Math.floor(y * f);
            y1 = Math.min(h, (int) Math.ceil((y + 1) * f));
            for (x = 0; x < largeurCible; x++)
            {
                x0 = (int) Math.floor(x * f);
                x1 = Math.min(l, (int) Math.ceil((x + 1) * f));
                somme = 0;
                n = 0;
                for (yy = y0; yy < y1; yy++)
                {
                    for (xx = x0; xx < x1; xx++)
                    {
                        somme += m[yy][xx];
                        n++;
                    }
                }
                out[y][x] = (n == 0) ? 255 : (int) (somme / n);
            }
        }
        return (out) ;
    }
	
    /**
     * Gris interpolé en (x, y), en coordonnées de pixel : le pixel i couvre [i ; i+1[.
     * Renvoie NaN si le point est hors de l'image.
     */
    public static double echantillon(int[][] g, double x, double y)
    {
    	int x0, y0 ;
        double gx, gy ;
        gx = x - 0.5;                 // centre du pixel i = i + 0.5
        gy = y - 0.5;
        x0 = (int) Math.floor(gx);
        y0 = (int) Math.floor(gy);
        if (x0 < 0 || y0 < 0 || x0 + 1 >= g[0].length || y0 + 1 >= g.length)
        {
            return (Double.NaN) ;
        }
        double fx, fy, haut, bas ;
        fx = gx - x0;
        fy = gy - y0;
        haut = g[y0][x0] * (1 - fx) + g[y0][x0 + 1] * fx;
        bas = g[y0 + 1][x0] * (1 - fx) + g[y0 + 1][x0 + 1] * fx;
        return (haut * (1 - fy) + bas * fy);
    }
}