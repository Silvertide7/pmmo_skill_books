package net.silvertide.pmmo_skill_books.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.silvertide.pmmo_skill_books.PMMOSkillBooks;
import net.silvertide.pmmo_skill_books.data.SkillGrantData;
import net.silvertide.pmmo_skill_books.grant.GrantMessages;
import net.silvertide.pmmo_skill_books.network.PacketHandler;
import net.silvertide.pmmo_skill_books.network.server_packets.SB_GrantSkill;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Lets the player pick which skill a multi-skill book improves. Skills are listed as cards on the left; the right side
 * previews the effect. Confirm sends {@link SB_GrantSkill}, and the server closes the screen once the grant succeeds.
 * <p>
 * Every sprite comes from {@link #TEXTURE}: the panel at the top, with the card and button states below it.
 * All positions are in pixels from the panel's top-left corner.
 */
@OnlyIn(Dist.CLIENT)
public class SkillGrantScreen extends Screen {
    private static final ResourceLocation TEXTURE = PMMOSkillBooks.id("textures/gui/gui_skill_grant.png");
    private static final int PANEL_WIDTH = 206;
    private static final int PANEL_HEIGHT = 137;

    private static final int SKILL_LIST_CENTER_X = 57;
    private static final int EFFECT_COLUMN_CENTER_X = 150;
    private static final int HEADING_Y = 15;
    private static final int EFFECT_PREVIEW_Y = 40;
    private static final int VISIBLE_CARD_COUNT = 4;
    /** How much of the next card shows below the list (about its top quarter), so players can tell the list scrolls. */
    private static final int PEEK_HEIGHT = 5;

    private static final int TEXT_HEADING = 0x000000;
    private static final int TEXT_NORMAL = 0x4F4231;
    private static final int TEXT_HOVERED = 0x000000;
    private static final int TEXT_PRESSED_OR_SELECTED = 0xFCF5E5;
    private static final int TEXT_DISABLED = 0x6A6969;

    // The scrollbar sits in the page margin left of the cards and only shows with more than VISIBLE_CARD_COUNT skills.
    // ponytail: drawn with fill() in the panel's colors; swap for a sprite in TEXTURE if it should match the art more.
    private static final int SCROLLBAR_X = 14;
    private static final int SCROLLBAR_WIDTH = 2;
    private static final int SCROLLBAR_MIN_THUMB_HEIGHT = 8;
    private static final int SCROLLBAR_TRACK = 0xFFE1C88C;
    private static final int SCROLLBAR_THUMB = 0xFF9D9265;
    private static final int SCROLLBAR_THUMB_ACTIVE = 0xFF4F4231;

    private final SkillGrantData book;
    private final List<SkillCard> skillCards = new ArrayList<>();
    private final PanelButton confirmButton;
    private final PanelButton closeButton;

    private int selectedCardIndex = -1;
    private int scrollOffset = 0;
    private boolean draggingScrollbar = false;

    public SkillGrantScreen(SkillGrantData book) {
        super(Component.empty());
        this.book = book;
        for (int i = 0; i < book.skills().size(); i++) {
            skillCards.add(new SkillCard(i));
        }
        confirmButton = new PanelButton(108, 109, "pmmo_skill_books.screen.grant_skill.confirm", this::hasSelection, this::sendPickToServer);
        closeButton = new PanelButton(150, 109, "pmmo_skill_books.screen.grant_skill.close", () -> true, this::onClose);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.blit(TEXTURE, panelLeft(), panelTop(), 0, 0, PANEL_WIDTH, PANEL_HEIGHT);

        drawCenteredText(graphics, Component.translatable("pmmo_skill_books.screen.grant_skill.choose_skill"),
                panelLeft() + SKILL_LIST_CENTER_X, panelTop() + HEADING_Y, 0.85F, 100, TEXT_HEADING);
        drawCenteredText(graphics, Component.translatable("pmmo_skill_books.screen.grant_skill.grant_effect"),
                panelLeft() + EFFECT_COLUMN_CENTER_X, panelTop() + HEADING_Y, 0.85F, 100, TEXT_HEADING);
        drawCenteredText(graphics, effectPreview(),
                panelLeft() + EFFECT_COLUMN_CENTER_X, panelTop() + EFFECT_PREVIEW_Y, 0.7F, 80, TEXT_HEADING);

        for (SkillCard card : skillCards) {
            card.render(graphics, mouseX, mouseY);
        }
        renderScrollbar(graphics, mouseX, mouseY);
        confirmButton.render(graphics, mouseX, mouseY);
        closeButton.render(graphics, mouseX, mouseY);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** "+3 Mining Levels" for the selected skill, or "+3 Skill Levels" before one is picked. */
    private Component effectPreview() {
        Component skill = hasSelection()
                ? GrantMessages.skillName(selectedSkill())
                : Component.translatable("pmmo_skill_books.screen.grant_skill.skill_placeholder");
        return GrantMessages.effect(book.applicationType(), book.applicationValue(), skill);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            // Offer the press to every area, not just until one takes it, so each also clears any stale pressed
            // state, for example from a release that happened outside the window. Areas never overlap.
            boolean anyPressed = false;
            for (PressableArea area : pressableAreas()) {
                anyPressed |= area.press(mouseX, mouseY);
            }
            if (anyPressed) {
                return true;
            }
            if (canScroll() && isOverScrollbar(mouseX, mouseY)) {
                draggingScrollbar = true;
                scrollToMouse(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            draggingScrollbar = false;
            for (PressableArea area : pressableAreas()) {
                area.release(mouseX, mouseY);
            }
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollbar) {
            scrollToMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        setScrollOffset(scrollOffset - (int) Math.signum(delta));
        return true;
    }

    private void setScrollOffset(int offset) {
        scrollOffset = Mth.clamp(offset, 0, maxScrollOffset());
    }

    private int maxScrollOffset() {
        return Math.max(0, skillCards.size() - VISIBLE_CARD_COUNT);
    }

    private boolean canScroll() {
        return maxScrollOffset() > 0;
    }

    private void renderScrollbar(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!canScroll()) {
            return;
        }
        int left = panelLeft() + SCROLLBAR_X;
        graphics.fill(left, scrollbarTop(), left + SCROLLBAR_WIDTH, scrollbarTop() + scrollbarHeight(), SCROLLBAR_TRACK);
        int thumbColor = draggingScrollbar || isOverScrollbar(mouseX, mouseY) ? SCROLLBAR_THUMB_ACTIVE : SCROLLBAR_THUMB;
        graphics.fill(left, thumbTop(), left + SCROLLBAR_WIDTH, thumbTop() + thumbHeight(), thumbColor);
    }

    /** Moves the list so the thumb's middle follows the mouse. */
    private void scrollToMouse(double mouseY) {
        double thumbTravel = scrollbarHeight() - thumbHeight();
        double fraction = (mouseY - scrollbarTop() - thumbHeight() / 2.0) / thumbTravel;
        setScrollOffset((int) Math.round(fraction * maxScrollOffset()));
    }

    private boolean isOverScrollbar(double mouseX, double mouseY) {
        int left = panelLeft() + SCROLLBAR_X;
        // One pixel of slack on the left, over the page edge. Cards ignore the mouse while it's over the bar.
        return mouseX >= left - 1 && mouseX < left + SCROLLBAR_WIDTH
                && mouseY >= scrollbarTop() && mouseY < scrollbarTop() + scrollbarHeight();
    }

    /** The track runs alongside the visible cards, down to the bottom of the peeking card. */
    private int scrollbarTop() {
        return panelTop() + SkillCard.LIST_Y;
    }

    private int scrollbarHeight() {
        return VISIBLE_CARD_COUNT * (SkillCard.HEIGHT + SkillCard.GAP) + PEEK_HEIGHT;
    }

    /** Shows how much of the list is visible, but never so small it's hard to grab. */
    private int thumbHeight() {
        return Math.max(SCROLLBAR_MIN_THUMB_HEIGHT, scrollbarHeight() * VISIBLE_CARD_COUNT / skillCards.size());
    }

    private int thumbTop() {
        return scrollbarTop() + (scrollbarHeight() - thumbHeight()) * scrollOffset / maxScrollOffset();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<PressableArea> pressableAreas() {
        List<PressableArea> areas = new ArrayList<>(skillCards);
        areas.add(confirmButton);
        areas.add(closeButton);
        return areas;
    }

    private boolean hasSelection() {
        return selectedCardIndex >= 0;
    }

    private String selectedSkill() {
        return book.skills().get(selectedCardIndex);
    }

    private void sendPickToServer() {
        PacketHandler.sendToServer(new SB_GrantSkill(selectedSkill()));
    }

    private int panelLeft() {
        return (width - PANEL_WIDTH) / 2;
    }

    private int panelTop() {
        return (height - PANEL_HEIGHT) / 2;
    }

    /** Draws scaled, word-wrapped text centered on (centerX, centerY), in screen coordinates. */
    private void drawCenteredText(GuiGraphics graphics, Component text, int centerX, int centerY, float scale, int lineWidth, int color) {
        if (text.getString().isEmpty()) {
            return;
        }

        float scaledTextWidth = font.width(text) * scale;
        float scaledLineHeight = font.lineHeight * scale;
        float wrappedWidth = Math.min(scaledTextWidth, lineWidth);
        int x = (int) ((centerX - wrappedWidth / 2) / scale);
        int y = (int) ((centerY - scaledLineHeight / 3) / scale);

        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, scale);
        graphics.drawWordWrap(font, text, x, y, (int) (lineWidth / scale), color);
        graphics.pose().popPose();
    }

    /**
     * Something on the panel that activates when the left mouse button is pressed and then released over it,
     * so moving off before letting go cancels, like vanilla buttons.
     */
    private abstract class PressableArea {
        private final int width;
        private final int height;
        protected boolean pressed = false;

        PressableArea(int width, int height) {
            this.width = width;
            this.height = height;
        }

        /** Screen x of the left edge. */
        abstract int left();

        /** Screen y of the top edge. */
        abstract int top();

        abstract void activate();

        boolean isActive() {
            return true;
        }

        boolean isMouseOver(double mouseX, double mouseY) {
            // One pixel of slack on every side, so the sprite's outline counts as part of it.
            return mouseX >= left() - 1 && mouseX < left() + width + 1
                    && mouseY >= top() - 1 && mouseY < top() + height + 1;
        }

        /** Returns true if this area took the press. */
        boolean press(double mouseX, double mouseY) {
            pressed = isActive() && isMouseOver(mouseX, mouseY);
            return pressed;
        }

        void release(double mouseX, double mouseY) {
            boolean shouldActivate = pressed && isActive() && isMouseOver(mouseX, mouseY);
            pressed = false;
            if (shouldActivate) {
                activate();
            }
        }
    }

    /** A small text button: Confirm or Close. */
    private class PanelButton extends PressableArea {
        private static final int WIDTH = 38;
        private static final int HEIGHT = 9;
        private static final int SPRITE_V_NORMAL = 194;
        private static final int SPRITE_V_HOVERED = 204;
        private static final int SPRITE_V_PRESSED = 214;
        private static final int SPRITE_V_DISABLED = 224;

        private final int x;
        private final int y;
        private final String labelKey;
        private final BooleanSupplier enabled;
        private final Runnable onActivate;

        PanelButton(int x, int y, String labelKey, BooleanSupplier enabled, Runnable onActivate) {
            super(WIDTH, HEIGHT);
            this.x = x;
            this.y = y;
            this.labelKey = labelKey;
            this.enabled = enabled;
            this.onActivate = onActivate;
        }

        @Override
        int left() {
            return panelLeft() + x;
        }

        @Override
        int top() {
            return panelTop() + y;
        }

        @Override
        boolean isActive() {
            return enabled.getAsBoolean();
        }

        @Override
        void activate() {
            onActivate.run();
        }

        void render(GuiGraphics graphics, int mouseX, int mouseY) {
            int spriteV;
            int textColor;
            if (!isActive()) {
                spriteV = SPRITE_V_DISABLED;
                textColor = TEXT_DISABLED;
            } else if (pressed) {
                spriteV = SPRITE_V_PRESSED;
                textColor = TEXT_PRESSED_OR_SELECTED;
            } else if (isMouseOver(mouseX, mouseY)) {
                spriteV = SPRITE_V_HOVERED;
                textColor = TEXT_HOVERED;
            } else {
                spriteV = SPRITE_V_NORMAL;
                textColor = TEXT_NORMAL;
            }

            graphics.blit(TEXTURE, left(), top(), 0, spriteV, WIDTH, HEIGHT);
            drawCenteredText(graphics, Component.translatable(labelKey), left() + WIDTH / 2, top() + HEIGHT / 2, 0.7F, 100, textColor);
        }
    }

    /**
     * One skill in the list. {@link #VISIBLE_CARD_COUNT} cards show at a time, plus the top of the next one; the rest are
     * scrolled away.
     */
    private class SkillCard extends PressableArea {
        private static final int WIDTH = 82;
        private static final int HEIGHT = 18;
        private static final int GAP = 2;
        private static final int LIST_X = 17;
        private static final int LIST_Y = 26;
        private static final int SPRITE_V_NORMAL = 137;
        private static final int SPRITE_V_HOVERED = 156;
        private static final int SPRITE_V_SELECTED = 175;

        private final int index;

        SkillCard(int index) {
            super(WIDTH, HEIGHT);
            this.index = index;
        }

        @Override
        int left() {
            return panelLeft() + LIST_X;
        }

        @Override
        int top() {
            return panelTop() + LIST_Y + visibleRow() * (HEIGHT + GAP);
        }

        @Override
        boolean isActive() {
            return isVisible();
        }

        @Override
        boolean isMouseOver(double mouseX, double mouseY) {
            return super.isMouseOver(mouseX, mouseY) && !(canScroll() && isOverScrollbar(mouseX, mouseY));
        }

        @Override
        void activate() {
            selectedCardIndex = index;
        }

        void render(GuiGraphics graphics, int mouseX, int mouseY) {
            boolean peeking = isPeeking();
            if (!isVisible() && !peeking) {
                return;
            }

            int spriteV;
            int textColor;
            if (selectedCardIndex == index) {
                spriteV = SPRITE_V_SELECTED;
                textColor = TEXT_PRESSED_OR_SELECTED;
            } else if (!peeking && isMouseOver(mouseX, mouseY)) {
                spriteV = SPRITE_V_HOVERED;
                textColor = TEXT_HOVERED;
            } else {
                spriteV = SPRITE_V_NORMAL;
                textColor = TEXT_NORMAL;
            }

            if (peeking) {
                graphics.enableScissor(left(), top(), left() + WIDTH, top() + PEEK_HEIGHT);
            }
            graphics.blit(TEXTURE, left(), top(), 0, spriteV, WIDTH, HEIGHT);
            drawCenteredText(graphics, GrantMessages.skillName(book.skills().get(index)),
                    left() + WIDTH / 2, top() + HEIGHT / 2, 0.7F, 90, textColor);
            if (peeking) {
                graphics.disableScissor();
            }
        }

        private int visibleRow() {
            return index - scrollOffset;
        }

        private boolean isVisible() {
            return visibleRow() >= 0 && visibleRow() < VISIBLE_CARD_COUNT;
        }

        /** The card just below the list, of which only the top {@link #PEEK_HEIGHT} pixels show. It can't be clicked. */
        private boolean isPeeking() {
            return visibleRow() == VISIBLE_CARD_COUNT;
        }
    }
}
