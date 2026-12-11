package fr.natsu.artemis.render;

import java.util.ArrayList;
import java.util.List;

import fr.natsu.artemis.module.model.JemModel;
import fr.natsu.artemis.module.model.ModelAnimator;
import fr.natsu.artemis.module.model.ModelRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.model.Model;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.client.render.model.entity.HumanoidModel;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.item.ItemStack;

public final class JemItemRenderer {

    private static final float PIXEL = 0.0625F;
    private static final float ITEM_SCALE = 0.5F;

    private JemItemRenderer() {
    }

    public static boolean renderHeld(ItemStack stack) {
        ModelRegistry.ItemEntry entry = ModelRegistry.findForItem(stack);
        if (entry == null) {
            return false;
        }
        JemModel model = prepare(entry);
        if (model == null) {
            return false;
        }
        GlStateManager.pushMatrix();
        GlStateManager.enableRescaleNormal();
        GlStateManager.scalef(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
        GlStateManager.scalef(-1.0F, -1.0F, 1.0F);
        applyEntryTransform(entry);
        model.render();
        GlStateManager.disableRescaleNormal();
        GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.popMatrix();
        return true;
    }

    public static boolean renderArmor(LivingEntity entity, ItemStack stack, int armorSlot) {
        ModelRegistry.ItemEntry entry = ModelRegistry.findForItem(stack);
        if (entry == null) {
            return false;
        }
        HumanoidModel biped = resolveBiped(entity);
        if (biped == null) {
            return false;
        }
        List<ModelPart> parts = resolveParts(biped, entry.attach, armorSlot);
        if (parts.isEmpty()) {
            return false;
        }
        JemModel model = prepare(entry);
        if (model == null) {
            return false;
        }
        for (ModelPart part : parts) {
            GlStateManager.pushMatrix();
            part.transform(PIXEL);
            applyEntryTransform(entry);
            model.render();
            GlStateManager.color4f(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
        return true;
    }

    private static JemModel prepare(ModelRegistry.ItemEntry entry) {
        JemModel model = ModelRegistry.getModel(entry.modelPath);
        if (model == null) {
            return null;
        }
        model.resetAnimation();
        if (!entry.animations.isEmpty()) {
            ModelAnimator.apply(model, entry.animations, Minecraft.getTime() / 1000.0D, 0.0D, 0.0D);
        }
        return model;
    }

    private static void applyEntryTransform(ModelRegistry.ItemEntry entry) {
        if (entry.offset[0] != 0.0F || entry.offset[1] != 0.0F || entry.offset[2] != 0.0F) {
            GlStateManager.translatef(entry.offset[0] * PIXEL, entry.offset[1] * PIXEL, entry.offset[2] * PIXEL);
        }
        if (entry.scale != 1.0F) {
            GlStateManager.scalef(entry.scale, entry.scale, entry.scale);
        }
    }

    private static HumanoidModel resolveBiped(LivingEntity entity) {
        EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof LivingEntityRenderer)) {
            return null;
        }
        Model model = ((LivingEntityRenderer<?>) renderer).getModel();
        return model instanceof HumanoidModel ? (HumanoidModel) model : null;
    }

    private static List<ModelPart> resolveParts(HumanoidModel biped, String attach, int armorSlot) {
        List<ModelPart> parts = new ArrayList<>();
        String target = attach;
        if (target == null) {
            switch (armorSlot) {
                case 4:
                    target = "head";
                    break;
                case 3:
                case 2:
                    target = "body";
                    break;
                default:
                    target = "legs";
                    break;
            }
        }
        if (target.equals("head")) {
            parts.add(biped.head);
        } else if (target.equals("body")) {
            parts.add(biped.body);
        } else if (target.equals("left_arm")) {
            parts.add(biped.leftArm);
        } else if (target.equals("right_arm")) {
            parts.add(biped.rightArm);
        } else if (target.equals("left_leg")) {
            parts.add(biped.leftLeg);
        } else if (target.equals("right_leg")) {
            parts.add(biped.rightLeg);
        } else if (target.equals("legs")) {
            parts.add(biped.leftLeg);
            parts.add(biped.rightLeg);
        } else if (target.equals("arms")) {
            parts.add(biped.leftArm);
            parts.add(biped.rightArm);
        }
        return parts;
    }
}
