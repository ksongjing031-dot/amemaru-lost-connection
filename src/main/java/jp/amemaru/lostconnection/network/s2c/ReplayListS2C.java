package jp.amemaru.lostconnection.network.s2c;

import jp.amemaru.lostconnection.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 大結晶の「記憶の再生」で見直せるストーリーイベントの一覧（本人が見たものと、サーバーで起きたもの）。
 * 12月6日：組（はじまり・階・街）ごとに、本人が見た順で並べて送る。{@code focus} は、本人がいちばん最後に見たものの番号（なければ −1。
 * 画面は、はじめにその組を開いて、そこまで送っておく）。
 */
public record ReplayListS2C(List<Entry> entries, int focus) {
    /** 送れる数の上限（12月6日：16階までで180ほど。階を足しても足りるよう、256 から広げた）。 */
    public static final int MAX_ENTRIES = 1024;

    /** {@code group} は組（{@code ch1}・{@code floor16}・{@code town}・{@code other}）。 */
    public record Entry(ResourceLocation event, String title, String group) {
    }

    public void encode(FriendlyByteBuf buf) {
        int n = Math.min(MAX_ENTRIES, entries.size());
        buf.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            Entry e = entries.get(i);
            buf.writeResourceLocation(e.event());
            buf.writeUtf(e.title(), 128);
            buf.writeUtf(e.group(), 32);
        }
        buf.writeVarInt(focus < n ? focus + 1 : 0);
    }

    public static ReplayListS2C decode(FriendlyByteBuf buf) {
        int n = Math.min(MAX_ENTRIES, buf.readVarInt());
        List<Entry> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new Entry(buf.readResourceLocation(), buf.readUtf(128), buf.readUtf(32)));
        }
        return new ReplayListS2C(List.copyOf(list), buf.readVarInt() - 1);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleReplayList(this));
    }
}
