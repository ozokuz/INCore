package ozokuz.incore.integration.ldlib.ui.research;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import ozokuz.incore.features.research.ResearchManager;
import ozokuz.incore.features.research.team.ResearchTeamResolver;

public record ResearchTreeQueuePayload(String nodeId) implements CustomPacketPayload {
    public static final Type<ResearchTreeQueuePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("incore", "research_tree_queue"));
    public static final StreamCodec<ByteBuf, ResearchTreeQueuePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    ResearchTreeQueuePayload::nodeId,
                    ResearchTreeQueuePayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResearchTreeQueuePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            ResourceLocation nodeId = ResourceLocation.tryParse(payload.nodeId());
            String teamId = ResearchTeamResolver.resolveTeamId(player);
            if (nodeId == null || teamId == null || teamId.isBlank()) {
                return;
            }
            ResearchManager.queueResearch(player.server, teamId, nodeId);
        });
    }
}
