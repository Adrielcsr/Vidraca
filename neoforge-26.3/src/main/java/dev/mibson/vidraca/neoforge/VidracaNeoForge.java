package dev.mibson.vidraca.neoforge;

import dev.mibson.vidraca.Vidraca;
import dev.mibson.vidraca.VidracaConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ModelEvent;

@Mod(value = Vidraca.MOD_ID, dist = Dist.CLIENT)
public final class VidracaNeoForge {
    public VidracaNeoForge(IEventBus barramento) {
        barramento.addListener(EventPriority.LOWEST, VidracaNeoForge::trocarModelos);
    }

    private static void trocarModelos(ModelEvent.ModifyBakingResult evento) {
        VidracaConfig config = VidracaConfig.carregar(FMLPaths.CONFIGDIR.get());
        evento.getBakingResult().blockStateModels().replaceAll((estado, modelo) ->
                Vidraca.deveConectar(estado, config) ? new ModeloVidroNeoForge(modelo, estado, config) : modelo);
    }
}
