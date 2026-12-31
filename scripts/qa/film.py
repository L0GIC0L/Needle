"""Looks into an MP4 file: it must have H.264 pictures and AAC sound of the same length, about six seconds."""
import struct
import sys


def boxes(data, start, end):
    while start + 8 <= end:
        size, kind = struct.unpack(">I4s", data[start:start + 8])
        head = 8
        if size == 1:
            size, head = struct.unpack(">Q", data[start + 8:start + 16])[0], 16
        if size < head:
            return
        yield kind.decode("latin1"), start + head, min(start + size, end)
        start += size


def find(data, path, start, end):
    for kind, a, b in boxes(data, start, end):
        if kind == path[0]:
            if len(path) == 1:
                yield a, b
            else:
                yield from find(data, path[1:], a, b)


data = open(sys.argv[1], "rb").read()
tracks = {}
for a, b in find(data, ["moov", "trak"], 0, len(data)):
    head = next(find(data, ["mdia", "mdhd"], a, b))[0]
    wide = data[head] == 1
    scale, length = struct.unpack(">IQ" if wide else ">II", data[head + (20 if wide else 12):head + (32 if wide else 20)])
    kind = data[next(find(data, ["mdia", "minf", "stbl", "stsd"], a, b))[0] + 12:][:4].decode("latin1")
    count = struct.unpack(">I", data[next(find(data, ["mdia", "minf", "stbl", "stsz"], a, b))[0] + 8:][:4])[0]
    tracks[kind] = (length / scale, count)
print(len(data), "bytes,", ", ".join(f"{k}: {s:.2f} s in {n} pieces" for k, (s, n) in tracks.items()))
ok = set(tracks) == {"avc1", "mp4a"} and all(5 < s < 7 for s, _ in tracks.values()) and abs(tracks["avc1"][0] - tracks["mp4a"][0]) < 0.3
sys.exit(0 if ok else 1)
