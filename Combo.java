package de.tripletap;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

/**
 * Tripple-Tap-Ablauf (Zustandsautomat, ein Schritt pro Tick mit optionaler Pause):
 * 1. Ziel schlagen
 * 2. Obsidian setzen
 * 3. Crystal auf das Obsidian setzen und zerschlagen
 * 4. Ziel in der Luft mit dem Totem schlagen
 * 5. Wieder Obsidian setzen
 * 6. Zweimal hintereinander Crystal setzen und zerschlagen
 */
public class Combo {
    private enum Step {
        HIT, OBSIDIAN_1, CRYSTAL_1, BREAK_1,
        AIR_HIT,
        OBSIDIAN_2, CRYSTAL_2, BREAK_2, CRYSTAL_3, BREAK_3,
        DONE
    }

    private boolean running;
    private Step step;
    private int wait;
    private int timeout;
    private LivingEntity target;
    private BlockPos obsidianPos;

    public void toggle(MinecraftClient mc) {
        if (running) {
            stop(mc, "Abgebrochen");
        } else {
            start(mc);
        }
    }

    private void start(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null || mc.interactionManager == null || mc.currentScreen != null) return;

        List<LivingEntity> list = w.getEntitiesByClass(LivingEntity.class,
                p.getBoundingBox().expand(8),
                e -> e != p && e.isAlive() && !e.isSpectator());
        target = list.stream().min(Comparator.comparingDouble(p::squaredDistanceTo)).orElse(null);
        if (target == null) {
            msg(p, "Kein Ziel in 8 Blöcken");
            return;
        }
        running = true;
        step = Step.HIT;
        wait = 0;
        timeout = Config.timeout;
        obsidianPos = null;
    }

    private void stop(MinecraftClient mc, String reason) {
        running = false;
        target = null;
        obsidianPos = null;
        if (mc.player != null) msg(mc.player, reason);
    }

    public void tick(MinecraftClient mc) {
        if (!running) return;
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null || mc.interactionManager == null || mc.currentScreen != null) {
            running = false;
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (target == null || !target.isAlive()) {
            stop(mc, "Ziel weg");
            return;
        }

        switch (step) {
            case HIT -> {
                select(p, Config.slotSword);
                lookAt(p, center(target));
                attack(mc, p, target);
                next(Step.OBSIDIAN_1);
            }
            case OBSIDIAN_1, OBSIDIAN_2 -> {
                BlockPos spot = pickSpot(w, p);
                if (spot == null) {
                    stop(mc, "Kein Platz für Obsidian");
                    return;
                }
                select(p, Config.slotObsidian);
                placeOn(mc, p, spot.down());
                obsidianPos = spot;
                next(step == Step.OBSIDIAN_1 ? Step.CRYSTAL_1 : Step.CRYSTAL_2);
            }
            case CRYSTAL_1, CRYSTAL_2, CRYSTAL_3 -> {
                if (!w.getBlockState(obsidianPos).isOf(Blocks.OBSIDIAN)) {
                    if (--timeout <= 0) stop(mc, "Obsidian wurde nicht gesetzt");
                    return;
                }
                select(p, Config.slotCrystal);
                placeOn(mc, p, obsidianPos);
                next(switch (step) {
                    case CRYSTAL_1 -> Step.BREAK_1;
                    case CRYSTAL_2 -> Step.BREAK_2;
                    default -> Step.BREAK_3;
                });
            }
            case BREAK_1, BREAK_2, BREAK_3 -> {
                List<EndCrystalEntity> crystals = w.getEntitiesByClass(EndCrystalEntity.class,
                        new Box(obsidianPos.up()).expand(1.0), e -> true);
                if (crystals.isEmpty()) {
                    if (--timeout <= 0) stop(mc, "Crystal nicht gefunden");
                    return;
                }
                EndCrystalEntity crystal = crystals.get(0);
                select(p, Config.slotSword);
                lookAt(p, center(crystal));
                attack(mc, p, crystal);
                next(switch (step) {
                    case BREAK_1 -> Step.AIR_HIT;
                    case BREAK_2 -> Step.CRYSTAL_3;
                    default -> Step.DONE;
                });
            }
            case AIR_HIT -> {
                // Warten, bis das Ziel durch die Explosion in der Luft ist
                if (target.isOnGround() && --timeout > 0) return;
                select(p, Config.slotTotem);
                lookAt(p, center(target));
                attack(mc, p, target);
                next(Step.OBSIDIAN_2);
            }
            case DONE -> stop(mc, "Kombo fertig");
        }
    }

    private void next(Step s) {
        step = s;
        wait = Config.stepDelay;
        timeout = Config.timeout;
    }

    private static void select(ClientPlayerEntity p, int slot1to9) {
        p.getInventory().selectedSlot = slot1to9 - 1;
    }

    private static void attack(MinecraftClient mc, ClientPlayerEntity p, net.minecraft.entity.Entity e) {
        mc.interactionManager.attackEntity(p, e);
        p.swingHand(Hand.MAIN_HAND);
    }

    /** Rechtsklick auf die Oberseite des Blocks {@code base}. */
    private static void placeOn(MinecraftClient mc, ClientPlayerEntity p, BlockPos base) {
        Vec3d hit = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        lookAt(p, hit);
        BlockHitResult res = new BlockHitResult(hit, Direction.UP, base, false);
        ActionResult r = mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, res);
        if (r.isAccepted()) p.swingHand(Hand.MAIN_HAND);
    }

    /** Freies Feld neben dem Ziel am Boden, das möglichst nah am Ziel liegt. */
    private BlockPos pickSpot(ClientWorld w, ClientPlayerEntity p) {
        BlockPos ground = target.getBlockPos();
        for (int i = 0; i < 8 && w.getBlockState(ground.down()).isAir(); i++) {
            ground = ground.down();
        }
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos c = ground.add(dx, 0, dz);
                if (!w.getBlockState(c).isAir()) continue;
                if (!w.getBlockState(c.up()).isAir() || !w.getBlockState(c.up(2)).isAir()) continue;
                if (!w.getBlockState(c.down()).isSideSolidFullSquare(w, c.down(), Direction.UP)) continue;
                Box box = new Box(c);
                if (box.intersects(target.getBoundingBox()) || box.intersects(p.getBoundingBox())) continue;
                if (p.getEyePos().distanceTo(Vec3d.ofCenter(c)) > 4.5) continue;
                double d = target.squaredDistanceTo(Vec3d.ofCenter(c));
                if (d < bestDist) {
                    bestDist = d;
                    best = c;
                }
            }
        }
        return best;
    }

    private static Vec3d center(net.minecraft.entity.Entity e) {
        return e.getBoundingBox().getCenter();
    }

    private static void lookAt(ClientPlayerEntity p, Vec3d v) {
        Vec3d eye = p.getEyePos();
        double dx = v.x - eye.x, dy = v.y - eye.y, dz = v.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        p.setYaw((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        p.setPitch((float) -Math.toDegrees(Math.atan2(dy, h)));
    }

    private static void msg(ClientPlayerEntity p, String s) {
        p.sendMessage(Text.literal("[TrippleTap] " + s), true);
    }
}
