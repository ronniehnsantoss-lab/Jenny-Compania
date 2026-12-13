package com.henrique.jennycompanion.chat;

import com.henrique.jennycompanion.entity.JennyEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class JennyChatHandler {

    private static final Set<String> IGNORADAS = Set.of(
            "para", "como", "isso", "esse", "essa", "este", "esta", "voce", "muito", "mais", "menos",
            "porque", "quando", "onde", "aqui", "agora", "entao", "tambem", "estou", "tava", "sobre",
            "minha", "meu", "seus", "suas", "pela", "pelo", "com", "uma", "que", "nao", "sim", "jenny",
            "vamos", "fazer", "estao", "tudo", "nada", "coisa", "aquele", "aquela", "gente");

    private static final Set<String> APOS_PARA = Set.of(
            "aqui", "ai", "ali", "jenny", "agora", "quieta", "ja", "um", "de");

    @SubscribeEvent
    public void aoConversar(ServerChatEvent event) {
        ServerPlayer jogador = event.getPlayer();
        String mensagem = event.getRawText();
        // Garante o acesso ao mundo na thread do servidor
        jogador.server.execute(() -> processar(jogador, mensagem));
    }

    private void processar(ServerPlayer jogador, String mensagem) {
        double raio = JennyEntity.RAIO_CONVERSA;
        jogador.serverLevel()
                .getEntitiesOfClass(JennyEntity.class, jogador.getBoundingBox().inflate(raio),
                        j -> j.isAlive() && j.distanceToSqr(jogador) <= raio * raio)
                .stream()
                // Prioriza a Jenny do próprio jogador; depois, a mais próxima
                .min(Comparator.<JennyEntity>comparingInt(j -> j.isOwnedBy(jogador) ? 0 : 1)
                        .thenComparingDouble(j -> j.distanceToSqr(jogador)))
                .ifPresent(jenny -> jenny.falar(responder(jenny, jogador, mensagem)));
    }

    private String responder(JennyEntity jenny, ServerPlayer jogador, String mensagem) {
        String texto = normalizar(mensagem);
        List<String> palavras = Arrays.asList(texto.split("[^a-z0-9]+"));
        int estagio = jenny.getEstagio();

        String comando = executarComando(jenny, jogador, palavras);
        if (comando != null) {
            return comando;
        }

        if (jogador.getHealth() <= 6.0F) {
            return porEstagio(estagio,
                    "Sua vida está baixa! Coma algo e se afaste do perigo.",
                    "Você tá mais pra lá do que pra cá! Come alguma coisa, campeão.",
                    "MEIO CORAÇÃO DE DRAMA! COME UM PÃO ANTES QUE EU HERDE SEUS ITENS!");
        }

        if (tem(palavras, "oi", "ola", "eae", "salve", "hey", "opa")
                || texto.matches("(?s).*\\b(bom dia|boa tarde|boa noite)\\b.*")) {
            return porEstagio(estagio,
                    "Olá! Como posso ajudar na sua sobrevivência?",
                    "Fala, meu consagrado! Sentiu saudade?",
                    "OI! Eu estava conversando com um cogumelo. Ele é péssimo ouvinte.");
        }
        if (tem(palavras, "diamante*", "miner*", "minerio*", "picareta*", "caverna*", "ouro", "ferro")) {
            return porEstagio(estagio,
                    "Para diamantes, explore perto de Y -58 e leve um balde de água.",
                    "Adoro quando você usa essa picareta dura... a de diamante, que quase não quebra!",
                    "Os diamantes me contaram que têm medo de você. Cave em silêncio.");
        }
        if (tem(palavras, "nether", "blaze*", "portal", "fortaleza*", "lava")) {
            return porEstagio(estagio,
                    "No Nether, use ao menos uma peça de ouro e leve resistência ao fogo.",
                    "Eu pego na vara do Blaze com todo prazer! Você distrai, eu recolho.",
                    "O Nether é só o Overworld com febre. Passa um paninho com água. Ah, não dá.");
        }
        if (tem(palavras, "comida", "fome", "comer", "pao", "carne", "bolo", "fazenda*")) {
            return porEstagio(estagio,
                    "Carne assada e pão sustentam bem. Que tal montar uma fazenda?",
                    "Fome? Eu também, mas só posso cheirar. Vida de NPC é sofrida.",
                    "Ofereço sopa de cascalho. Crocante e sem nenhum nutriente.");
        }
        if (tem(palavras, "creeper*", "zumbi*", "esqueleto*", "monstro*", "aranha*", "enderman", "mob", "mobs")) {
            return porEstagio(estagio,
                    "Mantenha distância de Creepers e ilumine a área para evitar monstros.",
                    "Creeper é aquele amigo que chega sussurrando e estoura o orçamento.",
                    "Convidei um Creeper pro chá. Péssima ideia. Ótima festa.");
        }
        if (tem(palavras, "casa*", "constru*", "base", "parede*", "telhado*", "bloco*", "madeira")) {
            return porEstagio(estagio,
                    "Uma boa casa precisa de porta, cama e bastante luz.",
                    "Essa casa vai ser um palácio ou mais um cubo de terra com porta?",
                    "Construa de cabeça pra baixo. Os móveis que se virem.");
        }

        if (mensagem.trim().endsWith("?")) {
            return porEstagio(estagio,
                    sortear("Boa pergunta! Eu diria que sim, mas vá com cuidado.",
                            "Não tenho certeza. Prepare-se bem antes de tentar.",
                            "Acho que vale testar em um lugar seguro primeiro."),
                    sortear("Segundo as vozes da minha cabeça cúbica: com certeza!",
                            "Pergunta de um milhão de esmeraldas. Vou chutar que não.",
                            "Se eu responder, você deixa o like?"),
                    sortear("A resposta é BATATA.",
                            "Sim. Não. Talvez. Depende do humor da lua quadrada.",
                            "Perguntei pra uma vaca. Ela disse 'muu', então é oficial."));
        }

        if (ThreadLocalRandom.current().nextBoolean()) {
            String contexto = comentarioDeContexto(jogador, estagio);
            if (contexto != null) {
                return contexto;
            }
        }

        return respostaUniversal(mensagem, estagio);
    }

    private String executarComando(JennyEntity jenny, ServerPlayer jogador, List<String> palavras) {
        if (tem(palavras, "status", "estagio")) {
            int segundos = jenny.getTempoConvivenciaTicks() / 20;
            String[] nomes = {"Educada", "Sem filtro", "Caótica"};
            return String.format("Estamos juntos há %d min e %d s. Estágio %d: %s.",
                    segundos / 60, segundos % 60, jenny.getEstagio(), nomes[jenny.getEstagio()]);
        }

        boolean parar = false;
        boolean seguir = false;
        for (int i = 0; i < palavras.size(); i++) {
            String p = palavras.get(i);
            String anterior = i > 0 ? palavras.get(i - 1) : "";
            String doisAntes = i > 1 ? palavras.get(i - 2) : "";
            boolean negado = anterior.equals("nao") || doisAntes.equals("nao");

            // "fica" em "onde fica...?" e "para" em "vamos para o Nether" não são ordens
            if ((tem(List.of(p), "fica", "fique", "espera", "espere", "pare") && !anterior.equals("onde"))
                    || (p.equals("para") && (i == palavras.size() - 1 || APOS_PARA.contains(palavras.get(i + 1))))) {
                parar = true;
            }
            if (tem(List.of(p), "segue", "siga", "seguir", "vem", "venha", "acompanha", "acompanhe")) {
                if (negado) {
                    parar = true;
                } else {
                    seguir = true;
                }
            }
        }

        if (!parar && !seguir) {
            return null;
        }
        if (jenny.getOwnerUUID() != null && !jenny.isOwnedBy(jogador)) {
            return "Desculpa, eu já tenho um parceiro de aventura.";
        }
        if (parar) {
            if (jenny.getOwnerUUID() == null) {
                jenny.tame(jogador);
            }
            jenny.esperar();
            return porEstagio(jenny.getEstagio(), "Certo, vou esperar aqui.",
                    "Tá bom, vou ficar aqui fazendo pose.",
                    "Virei um poste. Não me plante.");
        }
        jenny.seguir(jogador);
        return porEstagio(jenny.getEstagio(), "Claro, estou indo com você!",
                "Bora! Mas não me leva pra buraco com lava de novo.",
                "SEGUINDO! Sou sua sombra, só que com opiniões.");
    }

    private String comentarioDeContexto(ServerPlayer jogador, int estagio) {
        Level level = jogador.level();
        if (level.dimension() == Level.NETHER) {
            return porEstagio(estagio, "Cuidado: aqui no Nether, camas explodem.",
                    "Que calor! Meu pixel tá derretendo.",
                    "Este lugar cheira a churrasco de Ghast.");
        }
        if (level.dimension() == Level.END) {
            return porEstagio(estagio, "No End, cuidado com o vazio.",
                    "Não encara o Enderman, ele é tímido e bravo.",
                    "O vazio me chamou. Deixei no vácuo.");
        }
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        if (!level.isDay()) {
            return porEstagio(estagio, "Está escuro. Durma ou coloque tochas.",
                    "Vai dormir ou vai fazer live de madrugada?",
                    "A noite é um dia usando óculos escuros.");
        }
        if (level.isRaining()) {
            return porEstagio(estagio, "Está chovendo. É um bom momento para pescar.",
                    "Chuva boa pra pegar a vara... de pesca, seu mente poluída!",
                    "O céu está chorando porque você não me deu um peixe.");
        }
        return null;
    }

    private String respostaUniversal(String original, int estagio) {
        List<String> assuntos = new ArrayList<>();
        for (String palavra : original.split("[^\\p{L}]+")) {
            String simples = normalizar(palavra);
            if (simples.length() >= 4 && !IGNORADAS.contains(simples)) {
                assuntos.add(palavra.toLowerCase(Locale.ROOT));
            }
        }

        if (assuntos.isEmpty()) {
            return porEstagio(estagio, "Entendi! Pode me contar mais?",
                    "Hmm... profundo. Não entendi nada, mas profundo.",
                    "BLOP. Essa é minha resposta final.");
        }
        String a = assuntos.get(ThreadLocalRandom.current().nextInt(assuntos.size()));
        return String.format(porEstagio(estagio,
                sortear("Interessante você falar de \"%s\". Posso ajudar com isso?",
                        "Sobre \"%s\": vá preparado e leve comida.",
                        "Entendi, \"%s\". Conte comigo!"),
                sortear("\"%s\"? Isso dá um vídeo com thumbnail de boca aberta!",
                        "Você falou \"%s\" e eu já fiquei desconfiada.",
                        "Ah, \"%s\"... meu assunto favorito há três segundos."),
                sortear("\"%s\" é o nome do meu futuro porco.",
                        "Proíbo \"%s\" no meu reino de cascalho!",
                        "Comi a palavra \"%s\". Tinha gosto de terra.")), a);
    }

    private static boolean tem(List<String> palavras, String... chaves) {
        for (String chave : chaves) {
            boolean prefixo = chave.endsWith("*");
            String base = prefixo ? chave.substring(0, chave.length() - 1) : chave;
            for (String p : palavras) {
                if (prefixo ? p.startsWith(base) : p.equals(base)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private static String porEstagio(int estagio, String zero, String um, String dois) {
        return estagio == 0 ? zero : estagio == 1 ? um : dois;
    }

    private static String sortear(String... opcoes) {
        return opcoes[ThreadLocalRandom.current().nextInt(opcoes.length)];
    }
}
