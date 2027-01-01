package dev.mibson.vidraca.fabric;

import dev.mibson.vidraca.Vidraca;
import dev.mibson.vidraca.VidracaConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelModifier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

public final class VidracaFabric implements ClientModInitializer {
    private static final Identifier DEPOIS_DE_TODOS = Identifier.fromNamespaceAndPath(Vidraca.MOD_ID, "depois_de_todos");

    @Override
    public void onInitializeClient() {
        ModelLoadingPlugin.register(contexto -> {
            VidracaConfig config = VidracaConfig.carregar(FabricLoader.getInstance().getConfigDir());
            // O Continuity usa a WRAP_LAST_PHASE. Entrando depois dele, o vidro não é conectado duas vezes.
            contexto.modifyBlockModelAfterBake().addPhaseOrdering(ModelModifier.WRAP_LAST_PHASE, DEPOIS_DE_TODOS);
            contexto.modifyBlockModelAfterBake().register(DEPOIS_DE_TODOS, (modelo, ctx) ->
                    Vidraca.deveConectar(ctx.state(), config) ? new ModeloVidroFabric(modelo, ctx.state(), config) : modelo);
        });
    }
}
