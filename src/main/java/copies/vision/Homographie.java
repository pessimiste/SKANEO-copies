package copies.vision;

/** Transformation de perspective entre deux plans, définie par 4 paires de points. */
public final class Homographie
{

    private Homographie() { }

    /**
     * Calcule les 9 coefficients (h[8] = 1) de la transformation qui envoie chaque point src[i]
     * sur dst[i]. src et dst : 4 points {x, y}.
     */
    public static double[] calculer(double[][] src, double[][] dst)
    {
    	double x, y, u, v ;
    	int i ;
        if (src.length != 4 || dst.length != 4)
        {
            throw new IllegalArgumentException("Exactement 4 points attendus");
        }
        double[][] a = new double[8][];
        double[] b = new double[8];
        for (i = 0; i < 4; i++)
        {
            x = src[i][0] ;
            y = src[i][1] ;
            u = dst[i][0] ;
            v = dst[i][1] ;
            a[2 * i]     = new double[] { x, y, 1, 0, 0, 0, -x * u, -y * u };
            b[2 * i]     = u;
            a[2 * i + 1] = new double[] { 0, 0, 0, x, y, 1, -x * v, -y * v };
            b[2 * i + 1] = v;
        }
        double[] h = resoudre(a, b);
        return new double[] { h[0], h[1], h[2], h[3], h[4], h[5], h[6], h[7], 1 };
    }

    /** Applique la transformation au point (x, y) et renvoie {u, v}. */
    public static double[] appliquer(double[] h, double x, double y)
    {
        double w = h[6] * x + h[7] * y + h[8];
        return new double[] {
                (h[0] * x + h[1] * y + h[2]) / w,
                (h[3] * x + h[4] * y + h[5]) / w };
    }

    /** Résolution de a·x = b par élimination de Gauss avec choix du meilleur pivot. */
    private static double[] resoudre(double[][] a, double[] b)
    {
        int n = b.length, col, r, c, pivot ;
        for (col = 0; col < n; col++)
        {
            pivot = col;
            for (r = col + 1; r < n; r++)
            {
                if (Math.abs(a[r][col]) > Math.abs(a[pivot][col]))
                {
                	pivot = r;
                }
            }
            if (Math.abs(a[pivot][col]) < 1e-12)
            {
                throw new IllegalArgumentException("Points alignés ou confondus : transformation impossible");
            }
            double[] ligne = a[col]; a[col] = a[pivot];
            a[pivot] = ligne;
            double t = b[col]; b[col] = b[pivot];
            b[pivot] = t;

            for (r = col + 1; r < n; r++)
            {
                double f = a[r][col] / a[col][col];
                for (c = col; c < n; c++)
                {
                	a[r][c] -= f * a[col][c];
                }
                b[r] -= f * b[col];
            }
        }
        double[] x = new double[n];
        for (r = n - 1; r >= 0; r--)
        {
            double s = b[r];
            for (c = r + 1; c < n; c++)
            {
            	s -= a[r][c] * x[c];
            }
            x[r] = s / a[r][r];
        }
        return (x) ;
    }
}