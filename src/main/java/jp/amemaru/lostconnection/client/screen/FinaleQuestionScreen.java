package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.ClientFinale;
import jp.amemaru.lostconnection.client.KeyBindings;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.FinaleActionC2S;
import jp.amemaru.lostconnection.tower.finale.FinaleQuestion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 最終決戦の段階3「問いかけ」の答えの画面（12月7日。Phase 0-A 17章「全員の画面に、答えの選択肢4つと20字以内の自由記述欄（任意）」）。
 * NULL の確定の問いと、確定の4つの答え。ひとこと（20字まで。なくてもよい）を添えて「答える」。一人一度。閉じても、締め切りまでは
 * 「結び」キー（初期値 N）でもう一度開ける。
 */
public class FinaleQuestionScreen extends Screen {
    private static final int W = 300;
    private static final int H = 214;

    private int left;
    private int top;
    private int choice = -1;
    private EditBox field;
    private Button send;
    private static String draft = "";

    public FinaleQuestionScreen() {
        super(Component.translatable("screen.amemaru.finale_question.title"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = Math.max(4, (height - H) / 2);
        addRenderableWidget(new CrystalButton(left + W - 20, top + 5, 14, 12, Component.literal("×"), b -> onClose()));
        for (int i = 0; i < FinaleQuestion.CHOICES; i++) {
            int index = i;
            addRenderableWidget(new CrystalButton(left + 14, top + 62 + i * 22, W - 28, 18,
                    Component.translatable("finale.amemaru.answer." + i), b -> {
                        choice = index;
                        updateSend();
                    }));
        }
        field = new EditBox(font, left + 14, top + 164, W - 92, 14, Component.translatable("screen.amemaru.finale_question.text"));
        field.setMaxLength(FinaleQuestion.TEXT_MAX);
        field.setValue(draft);
        field.setResponder(text -> draft = text);
        addRenderableWidget(field);
        send = addRenderableWidget(new CrystalButton(left + W - 72, top + 163, 58, 16, Component.translatable("screen.amemaru.finale_question.send"),
                b -> {
                    if (choice >= 0) {
                        ModNetwork.sendToServer(new FinaleActionC2S("answer", choice, draft.strip()));
                        ClientFinale.markAnswered(choice);
                        draft = "";
                        onClose();
                    }
                }));
        updateSend();
    }

    private void updateSend() {
        if (send != null) {
            send.active = choice >= 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (field != null) {
            field.tick();
        }
        if (!ClientFinale.questionOpen()) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + W, top + H);
        graphics.drawCenteredString(font, title, left + W / 2, top + 7, UiStyle.TEXT_HEADER);
        int x = left + 14;
        UiStyle.wrapped(graphics, font, Component.translatable("finale.amemaru.question.text").getString(), x, top + 22, W - 28, 0xFFF4F6FA, 3);
        UiStyle.divider(graphics, left + 8, left + W - 8, top + 56);
        super.render(graphics, mouseX, mouseY, partialTick);
        if (choice >= 0) {
            // 選んだ答えに、答えの色の枠
            int y = top + 62 + choice * 22;
            int color = 0xFF000000 | FinaleQuestion.COLORS[choice];
            graphics.fill(left + 12, y - 2, left + W - 12, y - 1, color);
            graphics.fill(left + 12, y + 19, left + W - 12, y + 20, color);
            graphics.fill(left + 12, y - 2, left + 13, y + 20, color);
            graphics.fill(left + W - 13, y - 2, left + W - 12, y + 20, color);
        }
        graphics.drawString(font, Component.translatable("screen.amemaru.finale_question.text_hint", FinaleQuestion.TEXT_MAX), x, top + 152,
                UiStyle.TEXT_DIM, false);
        String left0 = Math.max(0, FinaleQuestion.TEXT_MAX - draft.codePointCount(0, draft.length())) + "";
        graphics.drawString(font, left0, left + W - 80 - font.width(left0), top + 182, UiStyle.TEXT_DIM, false);
        int seconds = ClientFinale.answerSeconds();
        Component foot = Component.translatable("screen.amemaru.finale_question.foot", seconds / 60, String.format("%02d", seconds % 60),
                KeyBindings.MUSUBI.getTranslatedKeyMessage());
        graphics.drawCenteredString(font, foot, left + W / 2, top + H - 14, UiStyle.TEXT_DIM);
    }
}
