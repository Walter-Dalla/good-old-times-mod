#!/usr/bin/env python3
"""Cuts the wires of RedPower 2 and the library that floods them out of .reference/ into a throwaway folder, so that
Compare.java can run them beside SignalEngine, WireMask and WireClass. The cut and the stubs of the game are those of
the redpower-logic case; this script adds dust, blocks of covers, the class table, blue alloy wire and the ribbon cable. Nothing is kept.
Usage: python3 -I slice.py <decompiled-named> <empty output folder>"""
import runpy
import sys
from pathlib import Path

sys.dont_write_bytecode = True
here = Path(__file__).resolve()
sys.path.insert(0, str(here.parents[2]))
from oracle import block, put

named, out = Path(sys.argv[1]), Path(sys.argv[2])
runpy.run_path(str(here.parents[1] / "redpower-logic/build.py"))


def change(path, *changes):
    file = out / path
    text = file.read_text()
    for old, new in changes:
        if text.count(old) != 1:
            sys.exit("slice.py: not once in %s: %s" % (path, old))
        text = text.replace(old, new)
    file.write_text(text)


# Dust gives its level to whoever asks and powers the blocks beside it; the library must refuse it while it searches.
change("net/minecraft/block/Block.java",
       ("{TileExtended t=t(w,x,y,z);if(t!=null)t.onBlockNeighborChange(n);}",
        "{if(id==55){w.dust(x,y,z);return;}TileExtended t=t(w,x,y,z);if(t!=null)t.onBlockNeighborChange(n);}"),
       ("int d){if(id==69)return w.getBlockMetadata(x,y,z)>0;", "int d){if(id==69||id==55)return w.getBlockMetadata(x,y,z)>0;"),
       ("int d){if(id==69)return w.getBlockMetadata(x,y,z)>0&&d==1;",
        "int d){if(id==55)return w.getBlockMetadata(x,y,z)>0;if(id==69)return w.getBlockMetadata(x,y,z)>0&&d==1;"),
       ("isSignalSource(){return id==69;}", "isSignalSource(){return id==69||id==55;}"))
# A block that goes away tells the six beside it, as the setBlock of the game does; the stub only takes it out.
change("eloraam/core/BlockMultipart.java", ("{w.setBlock(i,j,k,0);}", "{w.setBlock(i,j,k,0);w.around(i,j,k,0);}"))
# Every wire keeps its support, but in the worlds of the falling faces: there only stone holds.
change("net/minecraft/world/World.java",
       ("int s){return isSolidBlock(x,y,z);}", "int s){return !falls||isSolidBlock(x,y,z);}"),
       ("public void tick()", """public boolean liveDust,falls;
/** Dust that a strongly powered block beside it lights, and nothing else; it does not count dust. */
public void dust(int x,int y,int z){if(!liveDust)return;int now=0;int[][] d={{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};
for(int[] e:d)if(isSolidBlock(x+e[0],y+e[1],z+e[2]))for(int s=0;s<6;s++){int a=x+e[0]+d[s][0],b=y+e[1]+d[s][1],c=z+e[2]+d[s][2];int q=getBlock(a,b,c);
if(q!=0&&q!=55&&Block.BY_ID[q].hasDirectSignal(this,a,b,c,s))now=15;}
if(now!=getBlockMetadata(x,y,z))level(x,y,z,55,now);}
/** Sets a lever or dust and tells the blocks the game tells. */
public void level(int x,int y,int z,int id,int md){b.put(k(x,y,z),new int[]{id,md});around(x,y,z,id);around(x,y-1,z,id);}
public void tick()"""))

table = (named / "RedPowerWiring-2.0pr5b2/RedPowerWiring.java").read_text()
first, last = "RedPowerLib.addCompatibleMapping(0, 1);", "RedPowerLib.addCompatibleMapping(64, 65);"
put(out, "eloraam/core/Classes.java", "package eloraam.core; public class Classes { public static void add() {\n%s\n} }\n"
    % table[table.index(first):table.index(last) + len(last)])
blue = (named / "RedPowerWiring-2.0pr5b2/eloraam/wiring/TileBluewire.java").read_text()
put(out, "eloraam/wiring/TileBluewire.java", "package eloraam.wiring; public class TileBluewire extends TileWiring {\n%s\n}\n"
    % "\n".join(block(blue, head) for head in ("public int getExtendedID(", "public int getConnectClass(")))
put(out, "eloraam/control/TileRibbon.java", (named / "RedPowerControl-2.0pr5b2/eloraam/control/TileRibbon.java").read_text())
