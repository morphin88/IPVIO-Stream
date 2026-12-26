"""Plays a ready-made MPEG-TS file as an endless live stream, without ffmpeg (T-611: the maintainer's PC has none).

The file is repeated; clock (PCR), time stamps (PTS, DTS) and packet counters are rewritten on every round, so a player
sees one continuous stream. It is sent at the speed of its own clock, with a small lead for the player's first buffer."""
import time

PACKET = 188
LEAD = 2.0   # seconds sent ahead of real time


def _read_ts(b, i):
    return ((b[i] >> 1) & 7) << 30 | b[i + 1] << 22 | (b[i + 2] >> 1) << 15 | b[i + 3] << 7 | b[i + 4] >> 1


def _write_ts(b, i, v):
    v &= (1 << 33) - 1
    b[i] = (b[i] & 0xF0) | ((v >> 30) & 7) << 1 | 1
    b[i + 1] = (v >> 22) & 0xFF
    b[i + 2] = ((v >> 15) & 0x7F) << 1 | 1
    b[i + 3] = (v >> 7) & 0xFF
    b[i + 4] = (v & 0x7F) << 1 | 1


def parse(data):
    """(data, packets, duration of one round in 90 kHz ticks); a packet is (offset, pid, has payload, pcr at, pts at, dts at)."""
    packets, times = [], []
    for o in range(0, len(data) - PACKET + 1, PACKET):
        if data[o] != 0x47:
            raise ValueError("not an MPEG-TS file")
        pid = (data[o + 1] & 0x1F) << 8 | data[o + 2]
        afc = (data[o + 3] >> 4) & 3
        pcr = pts = dts = None
        p = o + 4
        if afc & 2:
            length = data[p]
            if length >= 7 and data[p + 1] & 0x10:
                pcr = p + 2
            p += 1 + length
        if afc & 1 and data[o + 1] & 0x40 and p + 14 <= o + PACKET and data[p:p + 3] == b"\x00\x00\x01":
            sid, flags = data[p + 3], data[p + 7]
            if 0xC0 <= sid <= 0xEF or sid == 0xBD:
                if flags & 0x80:
                    pts = p + 9
                    times.append(_read_ts(data, pts))
                if flags & 0x40:
                    dts = p + 14
        packets.append((o, pid, bool(afc & 1), pcr, pts, dts))
    if not times:
        raise ValueError("no time stamps in the file")
    return data, packets, max(times) - min(times) + 3600


def _pcr(b, i):
    return b[i] << 25 | b[i + 1] << 17 | b[i + 2] << 9 | b[i + 3] << 1 | b[i + 4] >> 7


def stream(parsed, write, stop=lambda: False):
    """Writes the file again and again with [write] until it raises or [stop] says so."""
    data, packets, duration = parsed
    counters, offset, t0, first = {}, 0, time.time(), None
    while True:
        out = bytearray()
        for o, pid, payload, pcr, pts, dts in packets:
            pk = bytearray(data[o:o + PACKET])
            if payload:
                counters[pid] = (counters.get(pid, -1) + 1) & 15
                pk[3] = (pk[3] & 0xF0) | counters[pid]
            if pcr is not None:
                clock = _pcr(data, pcr) + offset
                v = clock & ((1 << 33) - 1)
                i = pcr - o
                pk[i], pk[i + 1], pk[i + 2], pk[i + 3] = (v >> 25) & 0xFF, (v >> 17) & 0xFF, (v >> 9) & 0xFF, (v >> 1) & 0xFF
                pk[i + 4] = (pk[i + 4] & 0x7F) | (v & 1) << 7
                first = clock if first is None else first
                wait = (clock - first) / 90000 - (time.time() - t0) - LEAD
                if wait > 0 or len(out) >= 64 * PACKET:
                    write(bytes(out))
                    out = bytearray()
                    while wait > 0 and not stop():
                        time.sleep(min(wait, 0.2))
                        wait -= 0.2
            for at in (pts, dts):
                if at is not None:
                    _write_ts(pk, at - o, _read_ts(data, at) + offset)
            out += pk
            if stop():
                return
        write(bytes(out))
        offset += duration
