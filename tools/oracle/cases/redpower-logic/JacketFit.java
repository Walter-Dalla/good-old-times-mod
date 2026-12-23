import eloraam.core.*;
/** Which cover types the original accepts next to a jacketed wire. */
public class JacketFit{public static void main(String[] a){for(int t=0;t<14;t++){short[] c=new short[29];c[5]=(short)(t<<8);System.out.println("type "+t+" eighths="+CoverLib.getThicknessQuanta(5,t<<8)+" with jacket="+CoverLib.checkPlacement(32,c,64,true)+" jacket+floor wire="+CoverLib.checkPlacement(32,c,65,true));}}}
