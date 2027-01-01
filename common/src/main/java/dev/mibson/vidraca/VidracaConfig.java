package dev.mibson.vidraca;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Configuração lida de config/vidraca.properties. É relida a cada F3+T. */
public record VidracaConfig(boolean vidros, boolean paineis, boolean removerBrilhos) {
    private static final VidracaConfig PADRAO = new VidracaConfig(true, true, true);
    private static final String MODELO = """
            # Vidraça: configuração. Depois de salvar, aperte F3+T no jogo para aplicar.

            # Conecta os blocos de vidro (normal, colorido e fosco)
            vidros=true

            # Conecta os painéis de vidro
            paineis=true

            # Tira os risquinhos de brilho do meio dos vidros conectados
            # (um vidro sozinho continua com eles)
            remover_brilhos=true
            """;

    public static VidracaConfig carregar(Path pastaConfig) {
        Path arquivo = pastaConfig.resolve("vidraca.properties");
        try {
            if (Files.notExists(arquivo)) {
                Files.createDirectories(pastaConfig);
                Files.writeString(arquivo, MODELO, StandardCharsets.UTF_8);
                return PADRAO;
            }
            Properties p = new Properties();
            try (Reader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
                p.load(leitor);
            }
            return new VidracaConfig(ler(p, "vidros"), ler(p, "paineis"), ler(p, "remover_brilhos"));
        } catch (IOException | IllegalArgumentException e) {
            Vidraca.LOG.warn("Não consegui ler {}, usando a configuração padrão", arquivo, e);
            return PADRAO;
        }
    }

    /** Só "false" desliga; ausente ou inválido vale o padrão (ligado). */
    private static boolean ler(Properties p, String chave) {
        return !"false".equalsIgnoreCase(p.getProperty(chave, "true").trim());
    }
}
