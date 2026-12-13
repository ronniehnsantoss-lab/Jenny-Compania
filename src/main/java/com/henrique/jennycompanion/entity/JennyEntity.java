package com.henrique.jennycompanion.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class JennyEntity extends TamableAnimal implements GeoEntity {

    public static final int TICKS_ESTAGIO_1 = 10 * 60 * 20;
    public static final int TICKS_ESTAGIO_2 = 25 * 60 * 20;
    private static final int INTERVALO_FALA_ESPONTANEA = 2 * 60 * 20;
    private static final int ATRASO_RESPOSTA = 15;
    public static final double RAIO_CONVERSA = 16.0D;

    private static final EntityDataAccessor<Boolean> SEGUINDO =
            SynchedEntityData.defineId(JennyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FALANDO =
            SynchedEntityData.defineId(JennyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation TALK = RawAnimation.begin().thenLoop("talk");

    private static final String[][] FALAS_ESPONTANEAS = {
            {
                    "Dica: leve sempre tochas quando for minerar.",
                    "Nunca cave direto para baixo, por favor!",
                    "Já comeu hoje? Barriga cheia regenera vida.",
                    "Um balde de água salva vidas em cavernas com lava.",
                    "Diamantes aparecem mais nas camadas bem fundas, perto de Y -58."
            },
            {
                    "Eu pego na vara do Blaze com todo prazer!",
                    "Adoro quando você usa essa picareta dura...",
                    "E aí, galerinha! Deixa o like na minha picareta!",
                    "Meu hobby é olhar você cair no mesmo buraco duas vezes.",
                    "Se um Creeper te chamar de docinho, corre."
            },
            {
                    "EU SOU UMA GALINHA PRESA NUM CORPO DE JENNY. CÓ.",
                    "Declaro este bloco de terra meu primo de segundo grau.",
                    "Acabei de ver um Enderman dançando. Ou fui eu. Ou foi o bloco.",
                    "Quero morar numa fornalha. O aluguel é carvão.",
                    "Se a lava é quente, por que ela não usa ventilador? PENSA."
            }
    };

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Deque<String> falasPendentes = new ArrayDeque<>();

    private int tempoConvivenciaTicks;
    private int ticksAteFalaEspontanea = INTERVALO_FALA_ESPONTANEA;
    private int atrasoFala;
    private int ticksFalando;
    private boolean esperando;

    public JennyEntity(EntityType<? extends JennyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FollowOwnerGoal(this, 1.0D, 4.0F, 2.0F, false) {
            @Override
            public boolean canUse() {
                return isSeguindo() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isSeguindo() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D) {
            @Override
            public boolean canUse() {
                return !isSeguindo() && !esperando && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isSeguindo() && !esperando && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SEGUINDO, false);
        this.entityData.define(FALANDO, false);
    }

    public boolean isSeguindo() {
        return this.entityData.get(SEGUINDO);
    }

    public boolean isFalando() {
        return this.entityData.get(FALANDO);
    }

    public void seguir(Player jogador) {
        if (getOwnerUUID() == null) {
            tame(jogador);
        }
        this.esperando = false;
        this.entityData.set(SEGUINDO, true);
    }

    public void esperar() {
        this.esperando = true;
        this.entityData.set(SEGUINDO, false);
        getNavigation().stop();
    }

    public int getTempoConvivenciaTicks() {
        return tempoConvivenciaTicks;
    }

    public int getEstagio() {
        if (tempoConvivenciaTicks >= TICKS_ESTAGIO_2) {
            return 2;
        }
        return tempoConvivenciaTicks >= TICKS_ESTAGIO_1 ? 1 : 0;
    }

    /** Enfileira uma fala, enviada no chat após um pequeno atraso. */
    public void falar(String texto) {
        if (falasPendentes.isEmpty()) {
            atrasoFala = ATRASO_RESPOSTA;
        }
        if (falasPendentes.size() < 3) {
            falasPendentes.add(texto);
        }
    }

    private List<ServerPlayer> jogadoresProximos(ServerLevel level) {
        return level.getPlayers(p -> !p.isSpectator() && p.distanceToSqr(this) <= RAIO_CONVERSA * RAIO_CONVERSA);
    }

    private void enviarFala(ServerLevel level, String texto) {
        Component mensagem = Component.literal("<")
                .append(getDisplayName())
                .append("> ")
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(texto).withStyle(ChatFormatting.WHITE));
        jogadoresProximos(level).forEach(p -> p.sendSystemMessage(mensagem));
        ticksFalando = Math.max(40, Math.min(120, texto.length() * 2));
        this.entityData.set(FALANDO, true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }

        if (ticksFalando > 0 && --ticksFalando == 0) {
            this.entityData.set(FALANDO, false);
        }

        if (!falasPendentes.isEmpty() && --atrasoFala <= 0) {
            enviarFala(level, falasPendentes.poll());
            atrasoFala = 30;
        }

        // Só conta como convivência quando o dono (ou qualquer jogador, se não houver dono) está por perto
        boolean acompanhada = level.players().stream().anyMatch(p -> !p.isSpectator()
                && (getOwnerUUID() == null || p.getUUID().equals(getOwnerUUID()))
                && p.distanceToSqr(this) <= 32.0D * 32.0D);
        if (acompanhada && tempoConvivenciaTicks < Integer.MAX_VALUE) {
            tempoConvivenciaTicks++;
        }

        if (--ticksAteFalaEspontanea <= 0) {
            ticksAteFalaEspontanea = INTERVALO_FALA_ESPONTANEA;
            if (random.nextFloat() < 0.6F && !jogadoresProximos(level).isEmpty()) {
                String[] opcoes = FALAS_ESPONTANEAS[getEstagio()];
                falar(opcoes[random.nextInt(opcoes.length)]);
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()) {
            if (!level().isClientSide) {
                if (getOwnerUUID() == null) {
                    tame(player);
                    falar("Prazer, eu sou a Jenny! Escreva 'me segue' no chat quando quiser companhia.");
                } else {
                    falar(isOwnedBy(player) ? "Oi! É só falar comigo no chat." : "Oi! Eu já tenho um parceiro de aventura.");
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("tempoConvivenciaTicks", tempoConvivenciaTicks);
        tag.putInt("ticksAteFalaEspontanea", ticksAteFalaEspontanea);
        tag.putBoolean("seguindo", isSeguindo());
        tag.putBoolean("esperando", esperando);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        tempoConvivenciaTicks = tag.getInt("tempoConvivenciaTicks");
        if (tag.contains("ticksAteFalaEspontanea")) {
            ticksAteFalaEspontanea = tag.getInt("ticksAteFalaEspontanea");
        }
        this.entityData.set(SEGUINDO, tag.getBoolean("seguindo"));
        esperando = tag.getBoolean("esperando");
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob outro) {
        return null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "principal", 5, state -> {
            if (isFalando()) {
                return state.setAndContinue(TALK);
            }
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
