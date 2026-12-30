package jp.amemaru.lostconnection.casino;

import net.minecraft.nbt.CompoundTag;

/**
 * プレイヤーごとのカジノの記録（Phase 7 その3）：持っているチップ・今日買ったチップ（日は毎日4時に切り替わる）・ルーレットで
 * 続けて外した回数（称号「運命の女神に笑われた」）・勝負の数と勝った数・いちばん大きな勝ち。11月27日から、地下遊技場の持ち玉・
 * 持ちメダル（貯玉。台を離れても残り、交換所か台の画面でチップに戻す）と、遊んでいる台。
 */
public final class CasinoRecord {
    private long chips;
    private String boughtDay = "";
    private long bought;
    private int loseStreak;
    private int rounds;
    private int wins;
    private long bestWin;
    private long balls;
    private long medals;
    /**
     * 12月30日：持ち玉・持ちメダルの値打ち（借りたときの、チップ1枚の玉・メダルの数）。0 は、12月30日より前の決まりのとき
     * （チップ1枚で25個・5枚。{@code ParlorService#reconcileRates}）。
     */
    private int ballRate;
    private int medalRate;

    public long chips() {
        return chips;
    }

    public void setChips(long value) {
        chips = Math.max(0, value);
    }

    public void addChips(long delta) {
        chips = Math.max(0, chips + delta);
    }

    /** 今日（day）に買ったチップ。 */
    public long boughtOn(String day) {
        return day.equals(boughtDay) ? bought : 0;
    }

    public void addBought(String day, long amount) {
        if (!day.equals(boughtDay)) {
            boughtDay = day;
            bought = 0;
        }
        bought += amount;
    }

    public int loseStreak() {
        return loseStreak;
    }

    public void setLoseStreak(int value) {
        loseStreak = Math.max(0, value);
    }

    public int rounds() {
        return rounds;
    }

    public int wins() {
        return wins;
    }

    public long bestWin() {
        return bestWin;
    }

    /** 1回の勝負を書く（net：払い戻しから賭けた額を引いた数）。 */
    public void recordRound(long net) {
        rounds++;
        if (net > 0) {
            wins++;
            bestWin = Math.max(bestWin, net);
        }
    }

    /** 持ち玉（パチンコ）。 */
    public long balls() {
        return balls;
    }

    public void setBalls(long value) {
        balls = Math.max(0, value);
    }

    public void addBalls(long delta) {
        balls = Math.max(0, balls + delta);
    }

    /** 持ちメダル（スロット）。 */
    public long medals() {
        return medals;
    }

    public void setMedals(long value) {
        medals = Math.max(0, value);
    }

    public void addMedals(long delta) {
        medals = Math.max(0, medals + delta);
    }

    /** 持ち玉の値打ち（チップ1枚の玉の数。0 は12月30日より前の決まり）。 */
    public int ballRate() {
        return ballRate;
    }

    /** 持ちメダルの値打ち（チップ1枚のメダルの数。0 は12月30日より前の決まり）。 */
    public int medalRate() {
        return medalRate;
    }

    public void setRates(int balls, int medals) {
        ballRate = Math.max(0, balls);
        medalRate = Math.max(0, medals);
    }

    public void clear() {
        chips = 0;
        boughtDay = "";
        bought = 0;
        loseStreak = 0;
        rounds = 0;
        wins = 0;
        bestWin = 0;
        balls = 0;
        medals = 0;
        ballRate = 0;
        medalRate = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("chips", chips);
        tag.putString("boughtDay", boughtDay);
        tag.putLong("bought", bought);
        tag.putInt("loseStreak", loseStreak);
        tag.putInt("rounds", rounds);
        tag.putInt("wins", wins);
        tag.putLong("bestWin", bestWin);
        tag.putLong("balls", balls);
        tag.putLong("medals", medals);
        tag.putInt("ballRate", ballRate);
        tag.putInt("medalRate", medalRate);
        return tag;
    }

    public void load(CompoundTag tag) {
        chips = Math.max(0, tag.getLong("chips"));
        boughtDay = tag.getString("boughtDay");
        bought = tag.getLong("bought");
        loseStreak = tag.getInt("loseStreak");
        rounds = tag.getInt("rounds");
        wins = tag.getInt("wins");
        bestWin = tag.getLong("bestWin");
        balls = Math.max(0, tag.getLong("balls"));
        medals = Math.max(0, tag.getLong("medals"));
        ballRate = Math.max(0, tag.getInt("ballRate"));
        medalRate = Math.max(0, tag.getInt("medalRate"));
    }

    public void copyFrom(CasinoRecord other) {
        load(other.save());
    }
}
