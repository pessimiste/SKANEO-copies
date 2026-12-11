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
}