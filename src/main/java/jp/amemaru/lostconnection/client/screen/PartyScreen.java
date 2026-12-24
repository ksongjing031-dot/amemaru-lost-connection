package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.ClientParty;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.PartyActionC2S;
import jp.amemaru.lostconnection.network.c2s.PartyRenameC2S;
import jp.amemaru.lostconnection.network.s2c.PartyStateS2C;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * パーティの画面（Phase 4。Uキー）：メンバー（HP・レベル・リーダー）と、届いている誘い、誘える人（サーバーにいる人）。
 *
 * <ul>
 *   <li>リーダーは、メンバーを外す・リーダーを渡す、ができる。だれでも抜けられる。</li>
 *   <li>誘えるのは、パーティに入っていない人か、リーダー（6人まで。サーバーで確かめる）。</li>
 *   <li>12月22日：パーティの名前を、題の下に出す。リーダーは「名前を付ける」で名前を付けられる（16字まで。空で決めると消す）。</li>
 *   <li>12月24日（ご指示「パーティーが六人の時UIが見切れている。スクロール機能が欲しい」）：画面に入りきらないときは、メンバー・
 *       誘い・誘える人の欄を、パネルの中でスクロールする（マウスのホイール、または右の帯をつかんで動かす）。題・パーティの名前と、
 *       下のボタン（抜ける・決闘・閉じる・ページ）は動かない。入りきるときは、前と同じ形。</li>
 * </ul>
 */
public class PartyScreen extends Screen {
    /** 幅：名前（96）・HPのバー（40）・レベルの右に、リーダーのボタン（リーダーに・外す）が重ならない幅 */
    private static final int PANEL_WIDTH = 292;
    private static final int ROW = 16;
    private static final int MAX_MEMBERS_SHOWN = 6;
    private static final int PLAYERS_PER_PAGE = 5;
    /** 題とパーティの名前の行の高さ（この下から、スクロールする欄）。 */
    private static final int HEADER = 34;
    /** 画面の上下に残すすき間。 */
    private static final int MARGIN = 4;
    /** スクロールの帯（パネルの右の内側。リーダーのボタンの右）。 */
    private static final int BAR_INSET = 8;
    private static final int BAR_W = 3;

    private int left;
    private int top;
    /** パネルの高さ（メンバー・誘い・誘える人の数で決める） */
    private int panelHeight;
    private int version = -1;
    private int page;
    /** 誘える人（名前の順） */
    private final List<PlayerInfo> candidates = new ArrayList<>();
    /** 欄の上の端（スクロールしていないときの場所。描くときに scroll を引く）。 */
    private int membersTop;
    private int invitesTop;
    private int playersTop;
    /** 12月24日：スクロールする欄の、見えている所の上の端と高さ・欄ぜんぶの高さ・いまのスクロール（ピクセル）。 */
    private int contentTop;
    private int viewHeight;
    private int contentHeight;
    private int scroll;
    private int maxScroll;
    private boolean dragging;
    /** スクロールする欄のボタン（スクロールしていないときの高さ）。 */
    private record Scrolled(AbstractWidget widget, int baseY) {
    }

    private final List<Scrolled> scrolled = new ArrayList<>();
    /** 12月22日：リーダーが名前を書いているところか（作り直しても、書きかけを残す） */
    private boolean naming;
    private String draft = "";
    private EditBox nameBox;

    public PartyScreen() {
        super(Component.translatable("screen.amemaru.party.title"));
    }

    @Override
    protected void init() {
        version = ClientParty.version();
        PartyStateS2C state = ClientParty.state();
        boolean leader = ClientParty.selfIsLeader();
        UUID self = ClientParty.selfId();
        // 誘える人（サーバーにいる人のうち、自分とメンバーを除く）
        candidates.clear();
        if (minecraft != null && minecraft.getConnection() != null) {
            for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
                UUID id = info.getProfile().getId();
                if (!id.equals(self) && !ClientParty.isMember(id)) {
                    candidates.add(info);
                }
            }
        }
        candidates.sort(Comparator.comparing((PlayerInfo info) -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        int pages = Math.max(1, (candidates.size() + PLAYERS_PER_PAGE - 1) / PLAYERS_PER_PAGE);
        page = Mth.clamp(page, 0, pages - 1);
        int memberRows = state.inParty() ? Math.min(state.members().size(), MAX_MEMBERS_SHOWN) : 1;
        int inviteRows = state.invites().isEmpty() ? 1 : Math.min(state.invites().size(), 3);
        int playerRows = candidates.isEmpty() ? 1 : pages > 1 ? PLAYERS_PER_PAGE : candidates.size();
        int footer = pages > 1 ? 62 : 46;
        // 12月24日：画面に入りきらなければ、真ん中の欄（メンバー・誘い・誘える人）をスクロールする
        contentHeight = 14 + memberRows * ROW + 14 + inviteRows * ROW + 14 + playerRows * ROW;
        int available = height - MARGIN * 2;
        viewHeight = HEADER + contentHeight + footer > available ? Math.max(ROW * 2, available - HEADER - footer) : contentHeight;
        maxScroll = Math.max(0, contentHeight - viewHeight);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        panelHeight = HEADER + viewHeight + footer;
        left = (width - PANEL_WIDTH) / 2;
        top = Math.max(MARGIN, (height - panelHeight) / 2);
        contentTop = top + HEADER;
        scrolled.clear();

        // 12月22日：パーティの名前（リーダーだけ付けられる）
        nameBox = null;
        if (!state.inParty() || !leader) {
            naming = false;
        }
        int nameRowY = top + 21;
        if (naming) {
            nameBox = new EditBox(font, left + 96, nameRowY, 140, 12, Component.translatable("screen.amemaru.party.name"));
            nameBox.setMaxLength(PartyStateS2C.NAME_MAX);
            nameBox.setValue(draft);
            nameBox.setResponder(text -> draft = text);
            nameBox.setHint(Component.translatable("screen.amemaru.party.name_hint").withStyle(st -> st.withColor(0x6E7891)));
            addRenderableWidget(nameBox);
            setInitialFocus(nameBox);
            addRenderableWidget(small(left + PANEL_WIDTH - 52, nameRowY, 40, "screen.amemaru.party.name_set", b -> submitName()));
        } else if (state.inParty() && leader) {
            addRenderableWidget(small(left + PANEL_WIDTH - 104, nameRowY, 92,
                    state.partyName().isEmpty() ? "screen.amemaru.party.name_add" : "screen.amemaru.party.name_change", b -> {
                        naming = true;
                        draft = ClientParty.state().partyName();
                        rebuildWidgets();
                    }));
        }

        // メンバー
        membersTop = top + 48;
        int y = membersTop;
        int shown = 0;
        for (PartyStateS2C.Member member : state.members()) {
            if (shown++ >= MAX_MEMBERS_SHOWN) {
                break;
            }
            if (leader && !member.id().equals(self)) {
                UUID id = member.id();
                addScrolled(small(left + PANEL_WIDTH - 104, y - 2, 48, "screen.amemaru.party.promote",
                        b -> send(PartyActionC2S.Action.PROMOTE, id)));
                addScrolled(small(left + PANEL_WIDTH - 52, y - 2, 40, "screen.amemaru.party.kick",
                        b -> send(PartyActionC2S.Action.KICK, id)));
            }
            y += ROW;
        }
        if (!state.inParty()) {
            y += ROW;
        }

        // 届いている誘い
        invitesTop = y + 14;
        y = invitesTop;
        for (PartyStateS2C.Invite invite : state.invites()) {
            UUID from = invite.inviter();
            addScrolled(small(left + PANEL_WIDTH - 104, y - 2, 48, "screen.amemaru.party.accept",
                    b -> send(PartyActionC2S.Action.ACCEPT, from)));
            addScrolled(small(left + PANEL_WIDTH - 52, y - 2, 40, "screen.amemaru.party.decline",
                    b -> send(PartyActionC2S.Action.DECLINE, from)));
            y += ROW;
            if (y > invitesTop + ROW * 2) {
                break;
            }
        }
        if (state.invites().isEmpty()) {
            y += ROW;
        }

        // 誘える人
        playersTop = y + 14;
        boolean canInvite = !state.inParty() || leader;
        y = playersTop;
        for (int i = page * PLAYERS_PER_PAGE; i < Math.min(candidates.size(), (page + 1) * PLAYERS_PER_PAGE); i++) {
            UUID id = candidates.get(i).getProfile().getId();
            Button button = small(left + PANEL_WIDTH - 52, y - 2, 40, "screen.amemaru.party.invite",
                    b -> send(PartyActionC2S.Action.INVITE, id));
            button.active = canInvite;
            addScrolled(button);
            y += ROW;
        }
        layoutScrolled();
        if (pages > 1) {
            int arrowsY = top + panelHeight - 40;
            Button prev = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 64, arrowsY, 20, 14, Component.literal("<"),
                    b -> turn(-1)));
            Button next = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 32, arrowsY, 20, 14, Component.literal(">"),
                    b -> turn(1)));
            prev.active = page > 0;
            next.active = page < pages - 1;
        }

        int buttonY = top + panelHeight - 20;
        if (state.inParty()) {
            addRenderableWidget(new CrystalButton(left + 12, buttonY, 64, 16, Component.translatable("screen.amemaru.party.leave"),
                    b -> send(PartyActionC2S.Action.LEAVE, null)));
        }
        // 決闘（Phase 6 その4）：申し込む・受ける・観戦する画面
        addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 108, buttonY, 50, 16,
                Component.translatable("screen.amemaru.party.duel"), b -> jp.amemaru.lostconnection.client.ClientSocial.send("duel_open")));
        addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 54, buttonY, 42, 16,
                Component.translatable("screen.amemaru.status.close"), b -> onClose()));
    }

    private CrystalButton small(int x, int y, int w, String key, Button.OnPress press) {
        return new CrystalButton(x, y, w, 12, Component.translatable(key), press);
    }

    /** スクロールする欄のボタンを足す（今の y を、スクロールしていないときの高さとして覚える）。 */
    private void addScrolled(AbstractWidget widget) {
        addRenderableWidget(widget);
        scrolled.add(new Scrolled(widget, widget.getY()));
    }

    /** スクロールに合わせて、欄のボタンを動かす（見えている所に収まらないボタンは隠す）。 */
    private void layoutScrolled() {
        for (Scrolled one : scrolled) {
            int y = one.baseY() - scroll;
            one.widget().setY(y);
            one.widget().visible = y >= contentTop && y + one.widget().getHeight() <= contentTop + viewHeight;
        }
    }

    /** スクロールする（ピクセル。はしで止まる）。 */
    private void scrollTo(int value) {
        int next = Mth.clamp(value, 0, maxScroll);
        if (next != scroll) {
            scroll = next;
            layoutScrolled();
        }
    }

    /** スクロールの帯のつまみの高さ。 */
    private int thumbHeight() {
        return Mth.clamp(viewHeight * viewHeight / Math.max(1, contentHeight), 12, viewHeight);
    }

    private boolean overBar(double mouseX, double mouseY) {
        int x = left + PANEL_WIDTH - BAR_INSET;
        return maxScroll > 0 && mouseX >= x - 3 && mouseX < x + BAR_W + 3 && mouseY >= contentTop && mouseY < contentTop + viewHeight;
    }

    /** 帯をつかんだ所に合わせてスクロールする（つまみの真ん中がマウスに来るように）。 */
    private void dragTo(double mouseY) {
        int thumb = thumbHeight();
        double ratio = (mouseY - contentTop - thumb / 2.0) / Math.max(1, viewHeight - thumb);
        scrollTo((int) Math.round(Mth.clamp(ratio, 0.0, 1.0) * maxScroll));
    }

    /** 自動の写真用：いちばん下までスクロールする。 */
    public void ciScrollToEnd() {
        scrollTo(maxScroll);
    }

    /** スクロールできるか（いまの画面の大きさで、欄が入りきらないか）。 */
    public boolean canScroll() {
        return maxScroll > 0;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0 && mouseX >= left && mouseX < left + PANEL_WIDTH && mouseY >= top && mouseY < top + panelHeight) {
            scrollTo(scroll - (int) Math.signum(delta) * ROW);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && overBar(mouseX, mouseY)) {
            dragging = true;
            dragTo(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            dragTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void send(PartyActionC2S.Action action, UUID target) {
        ModNetwork.sendToServer(new PartyActionC2S(action, target));
    }

    /** 書いた名前を決める（空なら名前を消す。字数・NGワードはサーバーで確かめる）。 */
    private void submitName() {
        ModNetwork.sendToServer(new PartyRenameC2S(draft.strip()));
        naming = false;
        rebuildWidgets();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (naming && nameBox != null) {
            if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER || keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER) {
                submitName();
                return true;
            }
            if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                naming = false;
                rebuildWidgets();
                return true;
            }
            // 書いている間は、Uキーなどで画面が閉じないように、文字の入力を先に渡す
            if (nameBox.isFocused() && nameBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            if (nameBox.isFocused() && nameBox.canConsumeInput()) {
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void turn(int delta) {
        page += delta;
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        // パーティの様子が変わったら（入った・抜けた・誘われた）、ボタンを作り直す
        if (version != ClientParty.version()) {
            rebuildWidgets();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + PANEL_WIDTH, top + panelHeight);
        graphics.drawCenteredString(font, title, width / 2, top + 7, UiStyle.TEXT_HEADER);
        UiStyle.divider(graphics, left + 12, left + PANEL_WIDTH - 12, top + 19);
        PartyStateS2C state = ClientParty.state();
        // 12月22日：パーティの名前
        if (naming) {
            graphics.drawString(font, Component.translatable("screen.amemaru.party.name"), left + 12, top + 23, UiStyle.TEXT_HEADER, true);
        } else if (state.inParty()) {
            Component name = state.partyName().isEmpty()
                    ? Component.translatable("screen.amemaru.party.name_none")
                    : Component.translatable("screen.amemaru.party.name_shown", state.partyName());
            graphics.drawString(font, name, left + 12, top + 23, state.partyName().isEmpty() ? UiStyle.TEXT_DIM : UiStyle.TEXT_GOLD, true);
        }

        // 12月24日：ここから「誘える人」までは、スクロールする欄（見えている所の外は描かない）
        graphics.enableScissor(left + 2, contentTop, left + PANEL_WIDTH - 2, contentTop + viewHeight);
        // メンバー
        int x = left + 14;
        int membersY = membersTop - scroll;
        int invitesY = invitesTop - scroll;
        int playersY = playersTop - scroll;
        Component header = state.inParty()
                ? Component.translatable("screen.amemaru.party.members", state.members().size())
                : Component.translatable("screen.amemaru.party.members_none");
        graphics.drawString(font, header, x - 2, membersY - 12, UiStyle.TEXT_HEADER, true);
        int y = membersY;
        int shown = 0;
        for (PartyStateS2C.Member member : state.members()) {
            if (shown++ >= MAX_MEMBERS_SHOWN) {
                break;
            }
            drawMember(graphics, member, x, y);
            y += ROW;
        }
        if (!state.inParty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.party.none_hint"), x, y, UiStyle.TEXT_DIM, true);
        }

        // 誘い
        graphics.drawString(font, Component.translatable("screen.amemaru.party.invites"), x - 2, invitesY - 12, UiStyle.TEXT_HEADER, true);
        y = invitesY;
        long age = ClientParty.age();
        int count = 0;
        for (PartyStateS2C.Invite invite : state.invites()) {
            long remain = Math.max(0, invite.ticksLeft() - age);
            graphics.drawString(font, Component.translatable("screen.amemaru.party.invite_from", invite.name(), (remain + 19) / 20),
                    x, y, UiStyle.TEXT, true);
            y += ROW;
            if (++count > 2) {
                break;
            }
        }
        if (state.invites().isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.party.no_invites"), x, y, UiStyle.TEXT_DIM, true);
        }

        // 誘える人
        graphics.drawString(font, Component.translatable("screen.amemaru.party.players"), x - 2, playersY - 12, UiStyle.TEXT_HEADER, true);
        y = playersY;
        if (candidates.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.party.no_players"), x, y, UiStyle.TEXT_DIM, true);
        }
        for (int i = page * PLAYERS_PER_PAGE; i < Math.min(candidates.size(), (page + 1) * PLAYERS_PER_PAGE); i++) {
            graphics.drawString(font, candidates.get(i).getProfile().getName(), x, y, UiStyle.TEXT, true);
            y += ROW;
        }
        graphics.disableScissor();
        if (maxScroll > 0) {
            renderScrollBar(graphics, mouseX, mouseY);
        }
        if (state.inParty() && !ClientParty.selfIsLeader()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.party.leader_only"), x, top + panelHeight - 36,
                    UiStyle.TEXT_DIM, true);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /**
     * スクロールの帯（12月24日）：右の細い帯と、いま見えている所のつまみ。欄の上と下に、続きがあることを示す薄い影も描く。
     */
    private void renderScrollBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left + PANEL_WIDTH - BAR_INSET;
        int bottom = contentTop + viewHeight;
        graphics.fill(x, contentTop, x + BAR_W, bottom, 0x40FFFFFF);
        int thumb = thumbHeight();
        int thumbY = contentTop + Math.round((viewHeight - thumb) * (scroll / (float) maxScroll));
        boolean hot = dragging || overBar(mouseX, mouseY);
        graphics.fill(x, thumbY, x + BAR_W, thumbY + thumb, hot ? 0xFFCFEFFF : 0xFF8FD3FF);
        // 続きがある側に、パネルの色の影（はしで切れた行が、続きだと分かるように）と、欄のふちの細い線
        if (scroll > 0) {
            graphics.fillGradient(left + 4, contentTop, x - 2, contentTop + 9, 0xF0121A31, 0x00121A31);
        }
        if (scroll < maxScroll) {
            graphics.fillGradient(left + 4, bottom - 9, x - 2, bottom, 0x000E1428, 0xF00E1428);
        }
        graphics.fill(left + 10, contentTop - 1, x - 4, contentTop, 0x508FD3FF);
        graphics.fill(left + 10, bottom, x - 4, bottom + 1, 0x508FD3FF);
    }

    private void drawMember(GuiGraphics graphics, PartyStateS2C.Member member, int x, int y) {
        boolean self = member.id().equals(ClientParty.selfId());
        String name = (member.leader() ? "★" : "") + member.name() + (self ? " " + Component.translatable("screen.amemaru.party.you").getString() : "");
        int color = !member.online() ? UiStyle.TEXT_DIM : member.leader() ? UiStyle.TEXT_GOLD : UiStyle.TEXT;
        graphics.drawString(font, font.plainSubstrByWidth(name, 96), x, y, color, true);
        int barX = x + 100;
        if (!member.online()) {
            graphics.drawString(font, Component.translatable("hud.amemaru.party.offline"), barX, y, UiStyle.TEXT_DIM, true);
            return;
        }
        if (member.down()) {
            long remain = Math.max(0, member.downTicks() - ClientParty.age());
            graphics.drawString(font, Component.translatable("hud.amemaru.party.down", (remain + 19) / 20), barX, y, 0xFF6A5A, true);
            return;
        }
        graphics.fill(barX, y + 2, barX + 40, y + 6, 0xFF1B2030);
        float hp = Mth.clamp(member.hp(), 0.0F, 1.0F);
        int barColor = hp > 0.5F ? 0xFF52DC6E : hp > 0.25F ? 0xFFE8C860 : 0xFFF06A4A;
        graphics.fill(barX, y + 2, barX + Math.round(40 * hp), y + 6, barColor);
        graphics.drawString(font, "Lv" + member.level(), barX + 44, y, UiStyle.TEXT_DIM, true);
    }
}
