# 吃食茶酒

三样茶、三样酒、十五样吃食，都在创造模式的「吃食茶酒」页；暂停菜单里有「吃食茶酒图鉴」。
和原版食物一样恢复饱食度和饱和度，没有别的效果。茶和酒不饿也能喝。碗装的吃完还一只碗。

现在只从城镇铺子买，不能合成。数值和建议价都待调，价的单位是文。

| 物品 | ID | 饱食度 | 饱和度系数 | 建议价 |
|---|---|---|---|---|
| 粗茶 | `meridian_food:coarse_tea` | 1 | 0.1 | 2 |
| 清茶 | `meridian_food:green_tea` | 1 | 0.1 | 5 |
| 姜茶 | `meridian_food:ginger_tea` | 1 | 0.2 | 4 |
| 浊酒 | `meridian_food:turbid_wine` | 1 | 0.1 | 6 |
| 黄酒 | `meridian_food:yellow_wine` | 1 | 0.2 | 10 |
| 烧刀子 | `meridian_food:strong_liquor` | 1 | 0.1 | 14 |
| 馒头 | `meridian_food:mantou` | 5 | 0.5 | 3 |
| 烧饼 | `meridian_food:shaobing` | 5 | 0.6 | 4 |
| 包子 | `meridian_food:baozi` | 6 | 0.7 | 6 |
| 阳春面 | `meridian_food:yangchun_noodles` | 7 | 0.6 | 8 |
| 馄饨 | `meridian_food:wonton` | 7 | 0.7 | 9 |
| 白粥 | `meridian_food:congee` | 5 | 0.5 | 4 |
| 酱牛肉 | `meridian_food:braised_beef` | 8 | 0.8 | 12 |
| 烧鸡 | `meridian_food:roast_chicken` | 10 | 0.8 | 20 |
| 腊肉 | `meridian_food:cured_meat` | 6 | 0.8 | 9 |
| 卤豆干 | `meridian_food:dried_tofu` | 4 | 0.6 | 4 |
| 茶叶蛋 | `meridian_food:tea_egg` | 4 | 0.6 | 3 |
| 炒豆 | `meridian_food:fried_beans` | 2 | 0.3 | 2 |
| 咸菜 | `meridian_food:pickles` | 1 | 0.3 | 1 |
| 米糕 | `meridian_food:rice_cake` | 4 | 0.4 | 4 |
| 糖葫芦 | `meridian_food:tanghulu` | 3 | 0.2 | 3 |

## 食具

拿在手里是立体的，对着桌面或地面右键摆下，敲一下就收回来，底下没了会掉成物品。

| 物品 | ID | 说明 |
|---|---|---|
| 青瓷茶盏 | `meridian_food:celadon_teacup` | 只是摆设，不能喝 |
| 黑釉酒壶 | `meridian_food:wine_ewer` | 只是摆设，不能喝 |
| 酒碗 | `meridian_food:wine_bowl` | 只是摆设，不能喝 |
| 姜茶 | `meridian_food:ginger_tea` | 就是上面能喝的那壶：摆不下的地方右键是喝 |

## 给别的附属和数据包用

- 标签：`#meridian_food:teas` 茶、`#meridian_food:wines` 酒、`#meridian_food:dishes` 吃食。合成、烹饪和货单可以直接引用。
- 数值写在代码的 `FoodKind`。配方以后按原版格式写成数据包即可，不用改代码。
- 图标由图像模型出原图，再缩成 32×32 的物品图和 128×128 的图鉴图。
