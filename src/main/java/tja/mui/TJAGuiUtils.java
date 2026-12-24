package tja.mui;

import com.cleanroommc.modularui.utils.NumberFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import tja.TJAValues;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import java.awt.*;
import java.text.DecimalFormat;


public final class TJAGuiUtils {

    private TJAGuiUtils() {}

    public static void drawFluidForGui(FluidStack contents, long fluidAmount, long tankCapacity, long startX, long startY, long widthT, long heightT) {
        widthT--;
        final Fluid fluid = contents.getFluid();
        final ResourceLocation fluidStill = fluid.getStill();
        final TextureAtlasSprite fluidStillSprite = Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(fluidStill.toString());
        final int fluidColor = fluid.getColor(contents);
        long scaledAmount = fluidAmount * widthT / Math.max(1, tankCapacity);
        if (fluidAmount > 0 && scaledAmount < 1) {
            scaledAmount = 1;
        }
        if (scaledAmount > widthT) {
            scaledAmount = widthT;
        }
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        setGlColorFromInt(fluidColor, 200);

        final long xTileCount = scaledAmount / 16;
        final long xRemainder = scaledAmount - xTileCount * 16;
        final long yTileCount = heightT / 16;
        final long yRemainder = heightT - yTileCount * 16;

        final long yStart = startY + heightT;

        for (long xTile = 0; xTile <= xTileCount; xTile++) {
            for (long yTile = 0; yTile <= yTileCount; yTile++) {
                final long width = xTile == xTileCount ? xRemainder : 16;
                final long height = yTile == yTileCount ? yRemainder : 16;
                final long x = startX + xTile * 16;
                final long y = yStart - (yTile + 1) * 16;
                if (width > 0 && height > 0) {
                    final long maskTop = 16 - height;
                    final long maskRight = 16 - width;

                    drawFluidTexture(x, y, fluidStillSprite, maskTop, maskRight, 0.0);
                }
            }
        }
        GlStateManager.disableBlend();
    }

    public static void setGlColorFromInt(int colorValue, int opacity) {
        int i = (colorValue & 0xFF0000) >> 16;
        int j = (colorValue & 0xFF00) >> 8;
        int k = (colorValue & 0xFF);
        GlStateManager.color(i / 255.0f, j / 255.0f, k / 255.0f, opacity / 255.0f);
    }

    private static void drawFluidTexture(double xCoord, double yCoord, TextureAtlasSprite textureSprite, long maskTop, long maskRight, double zLevel) {
        final double uMin = textureSprite.getMinU();
        double uMax = textureSprite.getMaxU();
        final double vMin = textureSprite.getMinV();
        double vMax = textureSprite.getMaxV();
        uMax = uMax - maskRight / 16.0 * (uMax - uMin);
        vMax = vMax - maskTop / 16.0 * (vMax - vMin);

        final Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(xCoord, yCoord + 16, zLevel).tex(uMin, vMax).endVertex();
        buffer.pos(xCoord + 16 - maskRight, yCoord + 16, zLevel).tex(uMax, vMax).endVertex();
        buffer.pos(xCoord + 16 - maskRight, yCoord + maskTop, zLevel).tex(uMax, vMin).endVertex();
        buffer.pos(xCoord, yCoord + maskTop, zLevel).tex(uMin, vMin).endVertex();
        tessellator.draw();
    }

    @SideOnly(Side.CLIENT)
    public static void draw(double x, double y, int width, int height, ResourceLocation imageLocation) {
        drawSubArea(x, y, width, height, 0.0, 0.0, 1.0, 1.0, imageLocation);
    }

    @SideOnly(Side.CLIENT)
    public static void drawSubArea(double x, double y, int width, int height, double drawnU, double drawnV, double drawnWidth, double drawnHeight, ResourceLocation imageLocation) {
        //sub area is just different width and height
        double imageU = 0.0 + (drawnU);
        double imageV = 0.0 + (drawnV);
        Minecraft.getMinecraft().renderEngine.bindTexture(imageLocation);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuffer();
        bufferbuilder.begin(7, DefaultVertexFormats.POSITION_TEX);
        bufferbuilder.pos(x, y + height, 0.0D).tex(imageU, imageV + drawnHeight).endVertex();
        bufferbuilder.pos(x + width, y + height, 0.0D).tex(imageU + drawnWidth, imageV + drawnHeight).endVertex();
        bufferbuilder.pos(x + width, y, 0.0D).tex(imageU + drawnWidth, imageV).endVertex();
        bufferbuilder.pos(x, y, 0.0D).tex(imageU, imageV).endVertex();
        tessellator.draw();
    }

    @SideOnly(Side.CLIENT)
    public static void drawSelectionOverlay(int x, int y, int width, int height) {
        GlStateManager.disableDepth();
        GlStateManager.colorMask(true, true, true, false);
        GuiUtils.drawGradientRect(0, x, y, width, height, -2130706433, -2130706433);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.enableDepth();
        GlStateManager.enableBlend();
    }

    @SideOnly(Side.CLIENT)
    public static void drawItemStackOverlay(int x, int y, ItemStack itemStack, long amount) {
        drawItemStackOverlay(x, y, itemStack, amount, null);
    }

    @SideOnly(Side.CLIENT)
    public static void drawItemStackOverlay(int x, int y, ItemStack itemStack, long amount, @Nullable String altTxt) {
        final Minecraft mc = Minecraft.getMinecraft();
        final RenderItem itemRender = mc.getRenderItem();
        final int prevAmount = itemStack.getCount();
        itemStack.setCount(1);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 32.0F);
        GlStateManager.color(0.3F, 0.3F, 0.3F, 0.2F);
        GlStateManager.colorMask(true, true, false, true);
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.enableDepth();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        itemRender.renderItemAndEffectIntoGUI(itemStack, x, y);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.popMatrix();
        itemStack.setCount(prevAmount);
    }

    @SideOnly(Side.CLIENT)
    public static void drawItemStack(int x, int y, ItemStack itemStack, long amount) {
        drawItemStack(x, y, itemStack, amount, 18, 18, null);
    }

    @SideOnly(Side.CLIENT)
    public static void drawItemStack(int x, int y, ItemStack itemStack, long amount, int width, int height) {
        drawItemStack(x, y, itemStack, amount, width, height, null);
    }

    @SideOnly(Side.CLIENT)
    public static void drawItemStack(int x, int y, @Nonnull ItemStack itemStack, long amount, int width, int height, @Nullable String altTxt) {
        final Minecraft mc = Minecraft.getMinecraft();
        final RenderItem itemRender = mc.getRenderItem();
        final int prevAmount = itemStack.getCount();
        final double scaleWidth = width / 18.0;
        final double scaleHeight = height / 18.0;
        x = (int) Math.round((x + 1) / scaleWidth);
        y = (int) Math.round((y + 1) / scaleHeight);
        itemStack.setCount(1);
        GlStateManager.pushMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
        RenderHelper.enableGUIStandardItemLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0f, 240.0f);
        GlStateManager.scale(scaleWidth, scaleHeight, 1);
        itemRender.renderItemAndEffectIntoGUI(itemStack, x, y);
        itemRender.renderItemOverlayIntoGUI(mc.fontRenderer, itemStack, x, y, altTxt);
        GlStateManager.disableDepth();
        GlStateManager.scale(0.6, 0.6, 1.2);
        GlStateManager.translate(4, 18, 0);
        if (amount > 1) {
            final FontRenderer fontRenderer = mc.fontRenderer;
            final String s = NumberFormat.AMOUNT_TEXT.format(amount);
            fontRenderer.drawStringWithShadow(s, x / 0.6f - fontRenderer.getStringWidth(s) + 21, y / 0.6f, 0xFFFFFF);
        }
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();
        itemStack.setCount(prevAmount);
    }

    @SideOnly(Side.CLIENT)
    public static void drawFluidStack(int x, int y, @Nullable FluidStack fluidStack, long amount) {
        drawFluidStack(x, y, fluidStack, amount, 18, 18);
    }

    @SideOnly(Side.CLIENT)
    public static void drawFluidStack(int x, int y, @Nullable FluidStack fluidStack, long amount, int width, int height) {
        final FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
        GlStateManager.pushMatrix();
        if (fluidStack != null)
            TJAGuiUtils.drawFluidForGui(fluidStack, amount, amount, x + 1, y + 1, width - 1, height - 2);
        GlStateManager.translate(width - 18, height - 18, 1);
        GlStateManager.scale(0.6, 0.6, 1.2);
        final String s = NumberFormat.AMOUNT_TEXT.format(amount) + "L";
        fontRenderer.drawStringWithShadow(s, (x + 6) / 0.6f - fontRenderer.getStringWidth(s) + 21, (y + 12) / 0.6f, 0xFFFFFF);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    @SideOnly(Side.CLIENT)
    public static Dimension getBarSize(String name,
                                       String progressStr,
                                       String maxProgressStr,
                                       String progressSuffixStr,
                                       String maxProgressSuffixStr,
                                       String decimalFormat) {
        final int text = Minecraft.getMinecraft().fontRenderer.getStringWidth(name + " ");
        final double progress = Double.parseDouble(progressStr);
        final double  maxProgress = Double.parseDouble(maxProgressStr);
        final DecimalFormat progressFormat = new DecimalFormat(decimalFormat);
        final String percentage = String.format("%s%%", TJAValues.thousandFormat.format(progress / maxProgress * 100));
        final int progressWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(progressFormat.format(progress));
        final int slash = Minecraft.getMinecraft().fontRenderer.getStringWidth(" / ");
        final int maxProgressWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(progressFormat.format(maxProgress));
        final int colon = Minecraft.getMinecraft().fontRenderer.getStringWidth(" : ");
        final int percentageWidth = Minecraft.getMinecraft().fontRenderer.getStringWidth(percentage);
        final int progressSuffix = Minecraft.getMinecraft().fontRenderer.getStringWidth(progressSuffixStr);
        final int maxProgressSuffix = Minecraft.getMinecraft().fontRenderer.getStringWidth(maxProgressSuffixStr);
        return new Dimension(text + Math.max(50, progressWidth + progressSuffix + slash + maxProgressWidth + maxProgressSuffix + colon + percentageWidth),
                12);
    }

    @SideOnly(Side.CLIENT)
    public static void drawBar(int x,
                               int y,
                               String name,
                               String progressStr,
                               String maxProgressStr,
                               String progressSuffixStr,
                               String maxProgressSuffixStr,
                               int color,
                               String decimalFormat,
                               int nameColor) {
        final FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
        final int offsetX = fontRenderer.getStringWidth(name + " ");
        final double progress = Double.parseDouble(progressStr);
        final double maxProgress = Double.parseDouble(maxProgressStr);
        final DecimalFormat progressFormat = new DecimalFormat(decimalFormat);
        final String percentage = String.format("%s%%", TJAValues.thousandFormat.format(progress / maxProgress * 100));
        final int progressWidth = fontRenderer.getStringWidth(progressFormat.format(progress));
        final int slashWidth = fontRenderer.getStringWidth(" / ");
        final int maxProgressWidth = fontRenderer.getStringWidth(progressFormat.format(maxProgress));
        final int colonWidth = fontRenderer.getStringWidth(" : ");
        final int percentageWidth = fontRenderer.getStringWidth(percentage);
        final int progressSuffixWidth = fontRenderer.getStringWidth(progressSuffixStr);
        final int maxProgressSuffixWidth = fontRenderer.getStringWidth(maxProgressSuffixStr);
        final int totalLength = Math.max(50,
                progressWidth + progressSuffixWidth + slashWidth + maxProgressWidth + maxProgressSuffixWidth + colonWidth + percentageWidth + 6);
        final int barWidth = maxProgress == 0 ? 0 : (int) (totalLength * (progress / maxProgress));

        GlStateManager.disableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F);
        TJAGuiTextures.BASIC_BAR.draw(x + offsetX, y, totalLength, 12);
        Gui.drawRect(x + offsetX + 1,
                y + 1,
                Math.max(x + offsetX + 1, x + offsetX + barWidth - 1),
                y + 11, color);
        GlStateManager.enableBlend();
        fontRenderer.drawStringWithShadow(name, x, y + 2, nameColor);
        fontRenderer.drawStringWithShadow(progressFormat.format(progress), x + offsetX + 3, y + 2, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(progressSuffixStr, x + offsetX + 3 + progressWidth, y + 2, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(" / ", x + offsetX + 3 + progressWidth + progressSuffixWidth, y + 2, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(progressFormat.format(maxProgress),
                x + offsetX + 3 + progressWidth + progressSuffixWidth + slashWidth, y + 2, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(maxProgressSuffixStr,
                x + offsetX + 3 + progressWidth + progressSuffixWidth + slashWidth + maxProgressWidth, y + 2, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(" : ",
                x + offsetX + 3 + progressWidth + progressSuffixWidth + slashWidth + maxProgressWidth + maxProgressSuffixWidth, y + 2, 0xFFFFFF);
        fontRenderer.drawStringWithShadow(percentage,
                x + offsetX + 3 + progressWidth + progressSuffixWidth + slashWidth + maxProgressWidth + maxProgressSuffixWidth + colonWidth,
                y + 2, 0xFFFFFF);
    }

    @SideOnly(Side.CLIENT)
    public static void drawRectangle(int x, int y, int width, int height, float lineWidth, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.disableCull();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();

        float red = (float) (color >> 16 & 255) / 255.0F;
        float green = (float) (color >> 8 & 255) / 255.0F;
        float blue = (float) (color & 255) / 255.0F;
        float alpha = (float) (color >> 24 & 255) / 255.0F;
        GlStateManager.glLineWidth(lineWidth);
        GlStateManager.color(red, green, blue, alpha);

        final Tessellator tessellator = Tessellator.getInstance();
        final BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION);
        buffer.pos(x, y, 0).endVertex();
        buffer.pos(x + width, y, 0).endVertex();

        buffer.pos(x + width, y, 0).endVertex();
        buffer.pos(x + width, y + height, 0).endVertex();

        buffer.pos(x + width, y + height, 0).endVertex();
        buffer.pos(x, y + height, 0).endVertex();

        buffer.pos(x, y + height, 0).endVertex();
        buffer.pos(x, y, 0).endVertex();

        tessellator.draw();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }
}
