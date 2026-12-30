package tja.textures;

import codechicken.lib.render.BlockRenderer;
import codechicken.lib.render.CCRenderState;
import codechicken.lib.render.pipeline.IVertexOperation;
import codechicken.lib.texture.TextureUtils;
import codechicken.lib.vec.Cuboid6;
import codechicken.lib.vec.Matrix4;
import codechicken.lib.vec.TransformationList;
import codechicken.lib.vec.uv.IconTransformation;
import codechicken.lib.vec.uv.UVTransformationList;
import gregtech.client.renderer.cclop.UVMirror;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.ArrayUtils;
import tja.TJA;
import tja.TJAValues;

import java.util.ArrayList;
import java.util.List;

public final class TJATextures {

    private static final ThreadLocal<BlockRenderer.BlockFace> BLOCK_FACES = ThreadLocal.withInitial(BlockRenderer.BlockFace::new);
    public static final List<TextureUtils.IIconRegister> ICON_REGISTERS = new ArrayList<>();

    public static final TJAChestRenderer WOODEN_CHEST = new TJAChestRenderer(TJA.MOD_ID, "blocks/storage/wooden_chest");
    public static final TJAChestRenderer METAL_CHEST = new TJAChestRenderer(TJA.MOD_ID, "blocks/storage/metal_chest");

    public static final TJASimpleCubeRenderer SEABORGIUM = new TJASimpleCubeRenderer(TJA.MOD_ID, "blocks/casings/solid/seaborgium");
    public static final TJASimpleCubeRenderer HEAVY_QUARK_DEGENERATE_MATTER = new TJASimpleCubeRenderer(TJA.MOD_ID, "blocks/casings/solid/heavy_quark_degenerate_matter");
    public static final TJASimpleCubeRenderer ASSEMBLING_CASING = new TJASimpleCubeRenderer(TJA.MOD_ID, "blocks/casings/solid/assembling_casing");

    public static final TJASimpleOverlayRenderer SUPRA_SOLAR_PANEL_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/overlay_solar_panel_supra");
    public static final TJASimpleOverlayRenderer CREATIVE_ENERGY_COVER_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/creative_energy_cover_overlay");
    public static final TJASimpleOverlayRenderer CREATIVE_FLUID_COVER_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/creative_fluid_cover_overlay");
    public static final TJASimpleOverlayRenderer SUPER_HATCH_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/overlay/super_hatch_overlay");
    public static final TJASimpleOverlayRenderer CHISEL_ARCHITECTURE = new TJASimpleOverlayRenderer(TJAValues.ARCHITECTURE_CRAFT_MOD_ID, "items/chisel");
    public static final TJASimpleOverlayRenderer HAMMER = new TJASimpleOverlayRenderer(TJAValues.ARCHITECTURE_CRAFT_MOD_ID, "items/hammer");
    public static final TJASimpleOverlayRenderer SAW_BLADE = new TJASimpleOverlayRenderer(TJAValues.ARCHITECTURE_CRAFT_MOD_ID, "items/sawblade");
    public static final TJASimpleOverlayRenderer CHISEL = new TJASimpleOverlayRenderer(TJAValues.CHISEL_MOD_ID, "items/chisel_iron");
    public static final TJASimpleOverlayRenderer ENCHANTED_BOOK = new TJASimpleOverlayRenderer("minecraft", "items/book_enchanted");
    public static final TJASimpleOverlayRenderer ENCHANTING_TABLE = new TJASimpleOverlayRenderer("minecraft", "blocks/enchanting_table_top");
    public static final TJASimpleOverlayRenderer NAME_TAG = new TJASimpleOverlayRenderer("minecraft", "items/name_tag");
    public static final TJASimpleOverlayRenderer FISHING_ROD = new TJASimpleOverlayRenderer("minecraft", "items/fishing_rod_uncast");
    public static final TJASimpleOverlayRenderer CRAFTER = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/overlay/crafter_overlay");
    public static final TJASimpleOverlayRenderer OUTSIDE_OVERLAY_BASE = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/outside_overlay_base");
    public static final TJASimpleOverlayRenderer INSIDE_OVERLAY_BASE = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/inside_overlay_base");
    public static final TJASimpleOverlayRenderer VOID_ITEM_COVER_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/void_item_cover_overlay");
    public static final TJASimpleOverlayRenderer VOID_FLUID_COVER_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/void_fluid_cover_overlay");
    public static final TJASimpleOverlayRenderer VOID_ENERGY_COVER_OVERLAY = new TJASimpleOverlayRenderer(TJA.MOD_ID, "blocks/cover/void_energy_cover_overlay");
    public static final TJAOrientedOverlayRenderer PRINTER_OVERLAY = new TJAOrientedOverlayRenderer(TJA.MOD_ID, "overlay/printer", TJAOverlayFace.FRONT);

    @SideOnly(Side.CLIENT)
    public static void register(TextureMap textureMap) {
        TJA.LOGGER.info("Loading TJA meta tile entity texture sprites...");
        for (TextureUtils.IIconRegister iconRegister : ICON_REGISTERS) {
            iconRegister.registerIcons(textureMap);
        }
    }

    @SideOnly(Side.CLIENT)
    public static void renderFace(CCRenderState renderState, Matrix4 translation, IVertexOperation[] ops, EnumFacing face, Cuboid6 bounds, TextureAtlasSprite sprite) {
        BlockRenderer.BlockFace blockFace = BLOCK_FACES.get();
        blockFace.loadCuboidFace(bounds, face.getIndex());
        UVTransformationList uvList = new UVTransformationList(new IconTransformation(sprite));
        if (face.getIndex() == 0) {
            uvList.prepend(new UVMirror(0, 0, bounds.min.z, bounds.max.z));
        }
        renderState.setPipeline(blockFace, 0, blockFace.verts.length,
                ArrayUtils.addAll(ops, new TransformationList(translation), uvList));
        renderState.render();
    }
}
