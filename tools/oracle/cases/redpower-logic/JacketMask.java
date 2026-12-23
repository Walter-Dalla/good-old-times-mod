import eloraam.core.*;import eloraam.wiring.*;
/** Exits a jacketed cable keeps open under each cover type, in the original. */
public class JacketMask{public static void main(String[] a){Object o=eloraam.RedPowerBase.blockMicro;for(int t:new int[]{-1,0,3,4,5,10,11,12,13}){TileCable w=new TileCable();w.ConSides=65;if(t>=0){w.CoverSides=32;w.Covers[5]=(short)(t<<8);}int m=w.getConnectableMask();System.out.println("cover type "+t+" on x+: faceBits="+Integer.toHexString(m&0xffffff)+" centres="+Integer.toBinaryString(m>>24));}}}
