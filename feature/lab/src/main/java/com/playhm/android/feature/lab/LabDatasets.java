package com.playhm.android.feature.lab;

import java.util.List;

public final class LabDatasets {
    private LabDatasets() { }
    public static final class ProvinceData { public final String name; public final List<String> cities; public ProvinceData(String n, List<String> c) { name=n; cities=c; } }
    public static final class PrizeSlot { public final int index; public final String labelZh, labelEn; public PrizeSlot(int i, String z, String e) { index=i; labelZh=z; labelEn=e; } }
    public static final List<ProvinceData> PROVINCES = List.of(
        new ProvinceData("北京市", List.of("东城区","西城区","朝阳区","海淀区","丰台区","通州区","昌平区")),
        new ProvinceData("上海市", List.of("黄浦区","徐汇区","长宁区","静安区","浦东新区","闵行区","嘉定区")),
        new ProvinceData("广东省", List.of("广州市","深圳市","珠海市","佛山市","东莞市","中山市","惠州市")),
        new ProvinceData("浙江省", List.of("杭州市","宁波市","温州市","嘉兴市","湖州市","绍兴市","金华市")),
        new ProvinceData("江苏省", List.of("南京市","无锡市","苏州市","常州市","南通市","扬州市","徐州市")),
        new ProvinceData("四川省", List.of("成都市","绵阳市","德阳市","宜宾市","乐山市","南充市")),
        new ProvinceData("湖北省", List.of("武汉市","宜昌市","襄阳市","荆州市","黄石市","十堰市")),
        new ProvinceData("陕西省", List.of("西安市","宝鸡市","咸阳市","渭南市","延安市","榆林市"))
    );
    public static final List<PrizeSlot> PRIZE_SLOTS = List.of(
        new PrizeSlot(0,"一等奖 Pro","Grand Pro"), new PrizeSlot(1,"积分 +50","+50 Coins"),
        new PrizeSlot(2,"机械键盘","Mech Keybd"), new PrizeSlot(3,"谢谢参与","Try Again"),
        new PrizeSlot(4,"二等奖 Watch","Smart Watch"), new PrizeSlot(5,"积分 +20","+20 Coins"),
        new PrizeSlot(6,"开源贴纸","OSS Sticker"), new PrizeSlot(7,"积分 +10","+10 Coins")
    );
}
