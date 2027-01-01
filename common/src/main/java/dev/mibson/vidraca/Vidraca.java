package dev.mibson.vidraca;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Vidraca {
    public static final String MOD_ID = "vidraca";
    public static final Logger LOG = LoggerFactory.getLogger("Vidraca");

    private Vidraca() {
    }

    /** Diz se o modelo deste estado deve ser trocado pelo modelo conectado. */
    public static boolean deveConectar(BlockState estado, VidracaConfig config) {
        Block bloco = estado.getBlock();
        if (!"minecraft".equals(BuiltInRegistries.BLOCK.getKey(bloco).getNamespace())) {
            return false; // vidros de outros mods já têm modelo próprio
        }
        return ehPainel(bloco) ? config.paineis() : config.vidros() && ehVidro(bloco);
    }

    static boolean ehVidro(Block bloco) {
        return bloco == Blocks.GLASS || bloco instanceof StainedGlassBlock || bloco instanceof TintedGlassBlock;
    }

    static boolean ehPainel(Block bloco) {
        return bloco == Blocks.GLASS_PANE || bloco instanceof StainedGlassPaneBlock;
    }
}
