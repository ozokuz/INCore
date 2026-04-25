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

public record ResearchTreeCancelPayload(String nodeId) implements CustomPacketPayload {
    public static final Type<ResearchTreeCancelPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("incore", "research_tree_cancel"));
    public static final StreamCodec<ByteBuf, ResearchTreeCancelPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8,
                    ResearchTreeCancelPayload::nodeId,
                    ResearchTreeCancelPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResearchTreeCancelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            ResourceLocation nodeId = ResourceLocation.tryParse(payload.nodeId());
            String teamId = ResearchTeamResolver.resolveTeamId(player);
            if (nodeId == null || teamId == null || teamId.isBlank()) {
                return;
            }
            ResearchManager.cancelQueuedResearchCascade(player.server, teamId, nodeId);
        });
    }
}
