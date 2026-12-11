# ㉕ 11階のレア装備（掘削の拳）

![掘削の拳（正面・側面・背面・斜めと持ち物の枠）](rare_f11_sheet.png)

| 項目 | 内容 |
| --- | --- |
| 品 | 掘削の拳（モンクの籠手） |
| レアリティ | エピック |
| 世界観 | Phase 0-A 20章（確定）：11階のボス「掘削機兵グランドボーラー」のレア「掘削の拳（拳装備：防御を一部無視）」4%。出ないと少しずつ出やすくなる（天井）。掘削機兵の刃を、拳に合わせて打ち直した籠手。拳の先で小さな掘削の刃が回り、どんなに硬い鎧も、少しずつ削り取っていく |
| 数値【補完】 | 第3世代・必要Lv48・モンク・攻撃48・HP80・耐久760・装備で持ち主が決まる。**攻撃が当たるとき、敵の防御の30%を無視する**（特殊効果 `armor_pierce`。近接もスキルも。いくつあっても60%まで。`equipment/GearEffects#armorPierce`・`combat/CombatService`）。数値は霜銀の籠手（Lv24）の1.72倍（Lv48）を、レアなので少し上げた。修理は灼鋼の原石2・溶岩の核1。工房では作れない |
| 防御の無視の大きさ【補完】 | ダメージは「威力 × 100 ÷（100＋防御）」。11階の敵（防御 16〜40）なら、防御の30%を無視すると、与えるダメージが約4〜9%増える。硬い敵ほど効く（防御100なら約18%） |
| 形【補完】 | 11月30日のご指示「11層からは…役職の武器をもっと豪華なものに」で、ボスのレアも一段豪華な形。黒曜石の袖口と真鍮の帯・灼鋼の籠手・光る青い回路（甲・手首・両わき）・真鍮の台座・拳の先の、段になって細くなる掘削の刃（真鍮のらせんの溝・光る先の核）。Java 版の籠手と同じ「腕の座標」で組み、両手にはめる（`TwinWeapons`） |
| 動き | エピック：いつも掘削の刃が回り（1秒にひと回り）、攻撃・スキルのたびに速く4回まわる。光る所は青い回路と先の核（GeckoLib の `_glowmask`） |
| 描き方 | 手に持つと GeckoLib の立体（`geo/item/drill_fist.geo.json`・`models/item/drill_fist_3d.json`）、持ち物の枠・額縁・地面は2Dの絵（`textures/item/drill_fist_icon.png`。32×32） |
| 作り直し方 | データは `python3 tools/datagen/build_gear_scorch_steel.py`（ボスの落とし物は `tools/datagen/build_floor11_data.py` の `borer_rare`）。見た目は `python3 tools/artgen/make_scorch_steel_gear.py .`（灼鋼シリーズと一緒に）→ `python3 tools/artgen/enhance_icons.py . --only drill_fist_icon` |

## ゲームの中での確認

- CIの写真：`phase8_gear_f11_drill_fist`（灼鋼の道着のモンクで、両手にはめた前の姿）
- 自動テスト：`EquipmentGameTests.gearArmorPierceEffect`（エピック・第3世代・Lv48・モンク・防御の30%を無視（近接とスキル）・説明文・壊れると効かない）・
  `FloorGearGameTests.scorchSteelSeriesIsComplete`（GeckoLib で描く武器・工房では作れない・掘削機兵が4%で落とす）
