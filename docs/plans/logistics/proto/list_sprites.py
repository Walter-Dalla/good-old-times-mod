"""Lists every PNG of the original Logistics Pipes archive with its size (read from the IHDR chunk)."""
import struct, sys, zipfile
z = zipfile.ZipFile(sys.argv[1])
for name in sorted(z.namelist()):
    if name.lower().endswith('.png'):
        d = z.read(name)
        w, h = struct.unpack('>II', d[16:24])
        print(f'{w}x{h} {name}')
