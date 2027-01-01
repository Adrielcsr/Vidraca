package dev.mibson.vidraca;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Uma face de vidro recortada numa grade 3x3: borda de 1 pixel, miolo, borda de 1 pixel.
 * Cada pedaço de borda que encosta em vidro igual passa a usar a cor lisa do miolo.
 * Trabalha em cima da textura que estiver carregada, então respeita resource packs.
 */
final class FaceConectada {
    private static final float BORDA = 1f / 16f;
    private static final float EPS = 1e-4f;
    private static final int COMBINACOES = 512;
    private static final int LIMPO = 1 << 8;

    private final BakedQuad original;
    /** Eixos do mundo ao longo das arestas 0-1 (A) e 0-3 (B) do quad. */
    private final Direction.Axis eixoA;
    private final Direction.Axis eixoB;
    private final Direction braco;
    private final boolean painel;
    /** Canto de menor U/V do texel liso, em coordenadas do atlas, já no centro dele. */
    private final float lisoU;
    private final float lisoV;
    private final float escalaLisa;
    /** Listas imutáveis, calculadas sob demanda; recalcular em paralelo é inofensivo. */
    private final List<?>[] cache = new List<?>[COMBINACOES];

    private FaceConectada(BakedQuad q, Direction.Axis a, Direction.Axis b, Direction braco, boolean painel) {
        this.original = q;
        this.eixoA = a;
        this.eixoB = b;
        this.braco = braco;
        this.painel = painel;
        TextureAtlasSprite sprite = q.materialInfo().sprite();
        SpriteContents c = sprite.contents();
        int[] texel = texelLiso(c.byMipLevel[0], c.width(), c.height());
        this.lisoU = sprite.getU((texel[0] + 0.5f) / c.width());
        this.lisoV = sprite.getV((texel[1] + 0.5f) / c.height());
        // A face inteira cabe em meio texel. Não pode ser zero: o shader divide pela variação do UV.
        this.escalaLisa = 0.5f / Math.max(c.width(), c.height());
    }

    /** Devolve null quando o quad não é um retângulo simples dentro do bloco. */
    static FaceConectada criar(BakedQuad q, boolean painel) {
        Direction.Axis a = eixoDaAresta(q.position0(), q.position1());
        Direction.Axis b = eixoDaAresta(q.position0(), q.position3());
        if (a == null || b == null || a == b) return null;
        Vector3f quarto = new Vector3f(q.position1()).add(q.position3()).sub(q.position0());
        if (quarto.distance(q.position2()) > EPS) return null;
        for (int i = 0; i < 4; i++) {
            Vector3fc p = q.position(i);
            if (p.get(p.minComponent()) < -EPS || p.get(p.maxComponent()) > 1 + EPS) return null;
        }
        return new FaceConectada(q, a, b, painel ? bracoDoQuad(q) : null, painel);
    }

    /** Em qual braço do painel o quad está; null se for o poste central. */
    static Direction bracoDoQuad(BakedQuad q) {
        float x = (q.position0().x() + q.position2().x()) / 2 - 0.5f;
        float z = (q.position0().z() + q.position2().z()) / 2 - 0.5f;
        if (Math.max(Math.abs(x), Math.abs(z)) <= BORDA + EPS) return null;
        if (Math.abs(x) > Math.abs(z)) return x > 0 ? Direction.EAST : Direction.WEST;
        return z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    @SuppressWarnings("unchecked")
    List<BakedQuad> quads(long vizinhos, boolean removerBrilhos) {
        int mascara = 0;
        boolean algumLado = false;
        int bit = 0;
        for (int b = -1; b <= 1; b++) {
            for (int a = -1; a <= 1; a++) {
                if (a == 0 && b == 0) continue;
                if (conectado(vizinhos, a, b)) {
                    mascara |= 1 << bit;
                    algumLado |= a == 0 || b == 0;
                }
                bit++;
            }
        }
        // Num painel, todos os pedaços seguem a mesma regra de brilho, mesmo os que não encostam em nada.
        if (painel) algumLado |= vizinhos != 0;
        if (!algumLado) return List.of(original);
        if (removerBrilhos) mascara |= LIMPO;
        List<BakedQuad> pronto = (List<BakedQuad>) cache[mascara];
        if (pronto == null) cache[mascara] = pronto = montar(mascara);
        return pronto;
    }

    private boolean conectado(long vizinhos, int a, int b) {
        int dx = passo(Direction.Axis.X, a, b);
        int dy = passo(Direction.Axis.Y, a, b);
        int dz = passo(Direction.Axis.Z, a, b);
        if (painel && braco != null && dx == 0 && dz == 0) {
            return Vizinhanca.temBraco(vizinhos, dy, braco);
        }
        return Vizinhanca.tem(vizinhos, dx, dy, dz);
    }

    private int passo(Direction.Axis eixo, int a, int b) {
        return eixo == eixoA ? a : eixo == eixoB ? b : 0;
    }

    private static boolean bit(int mascara, int a, int b) {
        int i = (a + 1) + (b + 1) * 3;
        return (mascara >>> (i > 4 ? i - 1 : i) & 1) != 0;
    }

    private List<BakedQuad> montar(int mascara) {
        float a0 = original.position0().get(eixoA.ordinal());
        float a1 = original.position1().get(eixoA.ordinal());
        float b0 = original.position0().get(eixoB.ordinal());
        float b1 = original.position3().get(eixoB.ordinal());
        float[] cortesA = cortes(a0, a1);
        float[] cortesB = cortes(b0, b1);
        int colunas = cortesA.length - 1;
        int linhas = cortesB.length - 1;

        boolean[][] liso = new boolean[linhas][colunas];
        List<BakedQuad> saida = new ArrayList<>();
        for (int l = 0; l < linhas; l++) {
            for (int c = 0; c < colunas; c++) {
                int za = zona(cortesA[c], cortesA[c + 1]);
                int zb = zona(cortesB[l], cortesB[l + 1]);
                float desvioA = 0;
                float desvioB = 0;
                if (za == 0 && zb == 0) {
                    liso[l][c] = (mascara & LIMPO) != 0;
                } else if (za == 0 || zb == 0) {
                    liso[l][c] = bit(mascara, za, zb);
                } else {
                    boolean ladoA = bit(mascara, za, 0);
                    boolean ladoB = bit(mascara, 0, zb);
                    liso[l][c] = ladoA && ladoB && bit(mascara, za, zb);
                    // Só um lado conectado: a borda do outro lado continua reta por cima da quina.
                    if (ladoA && !ladoB) desvioA = -za * BORDA;
                    if (ladoB && !ladoA) desvioB = -zb * BORDA;
                }
                if (!liso[l][c]) {
                    saida.add(pedaco(cortesA[c], cortesA[c + 1], cortesB[l], cortesB[l + 1], desvioA, desvioB, false));
                }
            }
        }

        // Junta os pedaços lisos vizinhos em retângulos maiores, para não pesar.
        for (int l = 0; l < linhas; l++) {
            for (int c = 0; c < colunas; c++) {
                if (!liso[l][c]) continue;
                int fimC = c + 1;
                while (fimC < colunas && liso[l][fimC]) fimC++;
                int fimL = l + 1;
                while (fimL < linhas && linhaLisa(liso[fimL], c, fimC)) fimL++;
                for (int y = l; y < fimL; y++) {
                    for (int x = c; x < fimC; x++) liso[y][x] = false;
                }
                saida.add(pedaco(cortesA[c], cortesA[fimC], cortesB[l], cortesB[fimL], 0, 0, true));
            }
        }
        return List.copyOf(saida);
    }

    private static boolean linhaLisa(boolean[] linha, int de, int ate) {
        for (int i = de; i < ate; i++) {
            if (!linha[i]) return false;
        }
        return true;
    }

    private BakedQuad pedaco(float aIni, float aFim, float bIni, float bFim, float desvioA, float desvioB, boolean liso) {
        return new BakedQuad(
                posicao(aIni, bIni), posicao(aFim, bIni), posicao(aFim, bFim), posicao(aIni, bFim),
                uv(aIni + desvioA, bIni + desvioB, liso), uv(aFim + desvioA, bIni + desvioB, liso),
                uv(aFim + desvioA, bFim + desvioB, liso), uv(aIni + desvioA, bFim + desvioB, liso),
                original.direction(), original.materialInfo());
    }

    private Vector3fc posicao(float a, float b) {
        Vector3f p = new Vector3f(original.position0());
        p.setComponent(eixoA.ordinal(), a);
        p.setComponent(eixoB.ordinal(), b);
        return p;
    }

    private long uv(float a, float b, boolean liso) {
        float a0 = original.position0().get(eixoA.ordinal());
        float b0 = original.position0().get(eixoB.ordinal());
        float s = (a - a0) / (original.position1().get(eixoA.ordinal()) - a0);
        float t = (b - b0) / (original.position3().get(eixoB.ordinal()) - b0);
        float u = interpolar(UVPair.unpackU(original.packedUV0()), UVPair.unpackU(original.packedUV1()), UVPair.unpackU(original.packedUV3()), s, t);
        float v = interpolar(UVPair.unpackV(original.packedUV0()), UVPair.unpackV(original.packedUV1()), UVPair.unpackV(original.packedUV3()), s, t);
        if (liso) {
            // Mantém a orientação do UV (shaders calculam a tangente por ela), mas encolhe para dentro de um texel.
            TextureAtlasSprite sprite = original.materialInfo().sprite();
            u = lisoU + (u - sprite.getU(0.5f)) * escalaLisa;
            v = lisoV + (v - sprite.getV(0.5f)) * escalaLisa;
        }
        return UVPair.pack(u, v);
    }

    private static float interpolar(float v0, float v1, float v3, float s, float t) {
        return v0 + (v1 - v0) * s + (v3 - v0) * t;
    }

    /** Pontos de corte de {@code de} até {@code ate}, na mesma ordem do quad original. */
    private static float[] cortes(float de, float ate) {
        float[] pontos = new float[4];
        int n = 0;
        pontos[n++] = de;
        float primeiro = de < ate ? BORDA : 1 - BORDA;
        for (float corte : new float[] {primeiro, 1 - primeiro}) {
            if (corte > Math.min(de, ate) + EPS && corte < Math.max(de, ate) - EPS) pontos[n++] = corte;
        }
        pontos[n++] = ate;
        return java.util.Arrays.copyOf(pontos, n);
    }

    private static int zona(float p, float q) {
        float meio = (p + q) / 2;
        return meio < BORDA ? -1 : meio > 1 - BORDA ? 1 : 0;
    }

    private static Direction.Axis eixoDaAresta(Vector3fc p, Vector3fc q) {
        Direction.Axis achado = null;
        for (Direction.Axis eixo : Direction.Axis.values()) {
            if (Math.abs(p.get(eixo.ordinal()) - q.get(eixo.ordinal())) > EPS) {
                if (achado != null) return null;
                achado = eixo;
            }
        }
        return achado;
    }

    /** Acha um pixel com a cor mais comum do miolo, que é a cor "limpa" do vidro. */
    private static int[] texelLiso(NativeImage imagem, int largura, int altura) {
        int margemX = Math.max(1, Math.round(largura * BORDA));
        int margemY = Math.max(1, Math.round(altura * BORDA));
        java.util.Map<Integer, Integer> contagem = new java.util.HashMap<>();
        int melhorCor = 0;
        int melhorTotal = 0;
        for (int y = margemY; y < altura - margemY; y++) {
            for (int x = margemX; x < largura - margemX; x++) {
                int cor = imagem.getPixel(x, y);
                int total = contagem.merge(cor, 1, Integer::sum);
                if (total > melhorTotal) {
                    melhorTotal = total;
                    melhorCor = cor;
                }
            }
        }
        // O mais perto do centro, para ficar longe da borda.
        int[] melhor = {largura / 2, altura / 2};
        int menor = Integer.MAX_VALUE;
        for (int y = margemY; y < altura - margemY; y++) {
            for (int x = margemX; x < largura - margemX; x++) {
                int distancia = (x - largura / 2) * (x - largura / 2) + (y - altura / 2) * (y - altura / 2);
                if (distancia < menor && imagem.getPixel(x, y) == melhorCor) {
                    menor = distancia;
                    melhor = new int[] {x, y};
                }
            }
        }
        return melhor;
    }
}
