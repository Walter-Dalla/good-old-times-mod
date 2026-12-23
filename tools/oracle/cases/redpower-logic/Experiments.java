import eloraam.core.*;import eloraam.wiring.*;import eloraam.logic.*;import net.minecraft.world.*;import java.util.*;
/** Runs the original wires and gates in a fake world (no dust, covers or corners). */
public class Experiments{
 static class Probe extends TileExtended implements IRedPowerConnectable{int calls,last;public int getBlockID(){return 902;}public int getConnectableMask(){return 0x3fffffff;}public int getConnectClass(int s){return 18;}public int getCornerPowerMode(){return 0;}public int getPoweringMask(int c){return 0;}
  public void onBlockNeighborChange(int l){calls++;last=RedPowerLib.getPowerState(world,x,y,z,0x3fffffff,3);}}
 static TileWiring wire(World w,TileWiring t,int x,int y,int z,int md){w.put(x,y,z,900,t.getExtendedID(),t);t.ConSides=1;t.Metadata=md;return t;}
 static void refresh(World w){for(Object o:new ArrayList<Object>(w.te.values())){TileExtended t=(TileExtended)o;if(t instanceof TileWiring)((TileWiring)t).uncache();}for(Object o:new ArrayList<Object>(w.te.values())){TileExtended t=(TileExtended)o;t.onBlockNeighborChange(0);}}
 static TileLogic gate(World w,TileLogic t,int sub){w.put(0,1,0,901,t.getExtendedID(),t);t.Rotation=0;t.initSubType(sub);return t;}
 static String out(TileLogic g){int r=RedPowerLib.mapConToRot(g.getPoweringMask(0),0);return ((r&1)>0?"D":"-")+((r&2)>0?"T":"-")+((r&4)>0?"E":"-")+((r&8)>0?"F":"-");}
 static void latch(int mode,boolean wires,int len,boolean both){World w=new World();TileLogic g=gate(w,new TileLogicSimple(),0);g.Deadmap=mode;int n=3;
  if(wires)for(int s=-1;s<=1;s+=2)for(int d=1;d<=n;d++)wire(w,new TileRedwire(),0,1,s*d,0);int at=wires?n+1:1;
  w.put(0,1,at,69,0,null);w.put(0,1,-at,69,0,null);refresh(w);for(int i=0;i<10;i++)w.tick();
  StringBuilder s=new StringBuilder("latch mode="+mode+" wires="+wires+" pulse="+len+(both?" both":"")+" rest="+out(g)+" |");
  boolean setE=(g.Powered?false:true); int z=setE?-at:at; w.lever(0,1,z,true);if(both)w.lever(0,1,-z,true);s.append(" t0="+out(g));
  for(int i=1;i<=14;i++){if(i==len){w.lever(0,1,z,false);if(both)w.lever(0,1,-z,false);}w.tick();s.append(" "+out(g));}System.out.println(s+" in="+(setE?"E":"D"));}
 public static void main(String[] a){Object o1=eloraam.RedPowerBase.blockMicro,o2=eloraam.RedPowerLogic.blockLogic;RedPowerLib.addCompatibleMapping(0,1);for(int i=0;i<16;i++){RedPowerLib.addCompatibleMapping(0,2+i);RedPowerLib.addCompatibleMapping(1,2+i);for(int j=0;j<16;j++)RedPowerLib.addCompatibleMapping(19+j,2+i);RedPowerLib.addCompatibleMapping(18,2+i);RedPowerLib.addCompatibleMapping(18,19+i);}new net.minecraft.block.Block(902);
  for(int m=0;m<2;m++)for(boolean wi:new boolean[]{false,true})for(int len:new int[]{1,2,3,6})latch(m,wi,len,false);
  for(boolean wi:new boolean[]{false,true})latch(0,wi,5,true);
  latch(2,true,3,false);latch(2,true,5,true);
  // placement default of the latch
  // synchronizer
  for(int second:new int[]{0,1}){World w=new World();TileLogic g=gate(w,new TileLogicSimple(),13);w.put(0,1,1,69,0,null);w.put(0,1,-1,69,0,null);refresh(w);
   StringBuilder s=new StringBuilder("sync "+(second==1?"two edges during the pulse":"normal")+" |");
   w.lever(0,1,1,true);w.lever(0,1,-1,true);s.append(out(g));
   for(int i=1;i<=24;i++){if(i==2){w.lever(0,1,1,false);w.lever(0,1,-1,false);}
     w.tick();s.append(" "+out(g));
     if(second==1&&i==2){w.lever(0,1,1,true);w.lever(0,1,-1,true);} if(second==1&&i==6){w.lever(0,1,1,false);w.lever(0,1,-1,false);}
     if(i==12){w.lever(0,1,1,true);w.lever(0,1,-1,true);}if(i==15){w.lever(0,1,1,false);w.lever(0,1,-1,false);}}
   System.out.println(s+" Active="+g.Active+" Disabled="+g.Disabled);}
  // timer
  for(int wi=0;wi<4;wi++){World w=new World();TileLogic g=gate(w,new TileLogicPointer(),0);if((wi&1)>0)for(int d=1;d<5;d++)wire(w,new TileRedwire(),0,1,d,0);if((wi&2)>0)for(int d=1;d<5;d++)wire(w,new TileRedwire(),0,1,-d,0);refresh(w);
   List<Integer> up=new ArrayList<>(),len=new ArrayList<>();String p="----";int s0=0;for(int i=0;i<260;i++){w.tick();String o=out(g);if(!o.equals(p)){if(p.equals("----")){up.add(i);s0=i;}else len.add(i-s0);}p=o;}
   System.out.println("timer wiresMask="+wi+" rises="+up+" len="+len);}
  // counter: lower the max
  {World w=new World();TileLogicStorage g=(TileLogicStorage)gate(w,new TileLogicStorage(),0);wire(w,new TileRedwire(),1,1,0,0);refresh(w);TileLogicStorage.LogicStorageCounter c=(TileLogicStorage.LogicStorageCounter)g.getLogicStorage(TileLogicStorage.LogicStorageCounter.class);c.Count=8;c.CountMax=8;g.updateBlockChange();TileRedwire r=(TileRedwire)w.getBlockEntity(1,1,0);System.out.print("counter wire F at max="+r.PowerState);c.CountMax=5;System.out.print(" after lowering="+r.PowerState+" mask="+out(g));w.notify(1,1,0,1);System.out.println(" after any neighbour update near the wire="+r.PowerState+" count="+c.Count);}
  // cable end notification
  {World w=new World();wire(w,new TileInsulatedWire(),0,1,0,2);for(int d=1;d<6;d++)wire(w,new TileCable(),d,1,0,0);Probe p=new Probe();w.put(6,1,0,902,0,p);new net.minecraft.block.Block(902);w.put(-1,1,0,69,0,null);refresh(w);p.calls=0;w.lever(-1,1,0,true);System.out.print("cable: probe calls on="+p.calls+" power="+(p.last!=0));p.calls=0;w.lever(-1,1,0,false);System.out.println(" off="+p.calls+" power="+(p.last!=0));}
  // real code against flood by distance
  Random r=new Random(7);long bad=0,ev=0,nodes=0;for(int g=0;g<1500;g++){World w=new World();int S=3+r.nextInt(6);boolean mix=g%3==1,cab=g%3==2;List<int[]> lv=new ArrayList<>();
   for(int x=0;x<S;x++)for(int z=0;z<S;z++){int q=r.nextInt(10);if(q<6){int c=r.nextInt(2);TileWiring t=cab&&r.nextInt(3)>0?new TileCable():(mix||cab)&&r.nextBoolean()?new TileInsulatedWire():new TileRedwire();wire(w,t,x*1,1,z*1,t instanceof TileInsulatedWire?c:0);}else if(q<8){w.put(x,1,z,69,0,null);lv.add(new int[]{x,z,0});}}
   if(lv.isEmpty())continue;refresh(w);for(int e=0;e<12;e++){int[] l=lv.get(r.nextInt(lv.size()));l[2]^=1;w.lever(l[0],1,l[1],l[2]>0);ev++;
     if(!same(w,S))bad++;}}
  System.out.println("flood vs original: events="+ev+" different="+bad+" nodes compared="+cmp+" lit="+lit);
 }
 static long cmp,lit;
 static boolean same(World w,int S){ // node=cell,channel; strength by BFS over the original's own connection masks
  Map<String,Integer> f=new HashMap<>();ArrayDeque<int[]> q=new ArrayDeque<>();
  for(Object o:w.te.values()){TileWiring t=(TileWiring)o;if(t instanceof TileCable)continue;if(((IRedPowerWiring)t).scanPoweringStrength(t.getConnectionMask()|t.getExtConnectionMask(),0)>0&&levers(w,t)){push(f,q,t,0,255);}}
  while(!q.isEmpty()){int[] n=q.poll();int v=n[4];if(f.get(key(n[0],n[2],n[3]))!=v||v<=1)continue;TileWiring t=(TileWiring)w.getBlockEntity(n[0],1,n[2]);
   int[][] d={{0,0,-1,2},{0,0,1,3},{-1,0,0,4},{1,0,0,5}};for(int[] e:d){if((t.getConnectionMask()&RedPowerLib.getConDirMask(e[3]))==0)continue;Object o=w.getBlockEntity(n[0]+e[0],1,n[2]+e[2]);if(!(o instanceof TileWiring))continue;TileWiring u=(TileWiring)o;
    for(int ch=0;ch<=2;ch++)if(has(t,ch)&&has(u,ch)&&!(t instanceof TileCable&&n[3]!=ch))push(f,q,u,u instanceof TileCable?ch:0,v-1);}}
  for(Object o:w.te.values()){TileWiring t=(TileWiring)o;for(int ch=0;ch<=2;ch++){if(t instanceof TileCable?ch==0:ch>0)continue;cmp++;if(f.getOrDefault(key(t.x,t.z,ch),0)>0)lit++;int got=t instanceof TileCable?((TileCable)t).PowerState[ch-1]:t instanceof TileRedwire?((TileRedwire)t).PowerState:((TileInsulatedWire)t).PowerState;if(got!=f.getOrDefault(key(t.x,t.z,ch),0))return false;}}
  return true;}
 static boolean levers(World w,TileWiring t){int[][] d={{0,-1,2},{0,1,3},{-1,0,4},{1,0,5}};for(int[] e:d)if((t.getConnectionMask()&RedPowerLib.getConDirMask(e[2]))>0&&w.getBlock(t.x+e[0],1,t.z+e[1])==69&&w.getBlockMetadata(t.x+e[0],1,t.z+e[1])>0)return true;return false;}
 static boolean has(TileWiring t,int ch){return t instanceof TileCable?ch>0:t instanceof TileRedwire?ch==0:ch==0||ch==t.Metadata+1;}
 static String key(int x,int z,int c){return x+","+z+","+c;}
 static void push(Map<String,Integer> f,ArrayDeque<int[]> q,TileWiring t,int ch,int v){String k=key(t.x,t.z,ch);if(f.getOrDefault(k,0)<v){f.put(k,v);q.add(new int[]{t.x,1,t.z,ch,v});}}
}
