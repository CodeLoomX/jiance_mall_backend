package com.jiance.business.content.vo;

import java.io.Serializable;

/**
 * 首页推荐商品 / 搜索商品卡片 VO（只读聚合自 biz_product）
 */
public class HomeProductCardVO implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String category;
    private String homeTag;
    private String priceLabel;
    private String iconUrl;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public String getHomeTag()
    {
        return homeTag;
    }

    public void setHomeTag(String homeTag)
    {
        this.homeTag = homeTag;
    }

    public String getPriceLabel()
    {
        return priceLabel;
    }

    public void setPriceLabel(String priceLabel)
    {
        this.priceLabel = priceLabel;
    }

    public String getIconUrl()
    {
        return iconUrl;
    }

    public void setIconUrl(String iconUrl)
    {
        this.iconUrl = iconUrl;
    }

    private Integer saleVersion;
    public Integer getSaleVersion() { return saleVersion; }
    public void setSaleVersion(Integer value) { saleVersion = value; }

    private Boolean onlinePayEnabled;
    public Boolean getOnlinePayEnabled() { return onlinePayEnabled; }
    public void setOnlinePayEnabled(Boolean value) { onlinePayEnabled = value; }

    private String iconType;
    public String getIconType() { return iconType; }
    public void setIconType(String value) { iconType = value; }

    private Integer priceFen;
    public Integer getPriceFen() { return priceFen; }
    public void setPriceFen(Integer value) { priceFen = value; }

    private String unit;
    public String getUnit() { return unit; }
    public void setUnit(String value) { unit = value; }

    private Integer shortcut;
    public Integer getShortcut() { return shortcut; }
    public void setShortcut(Integer value) { shortcut = value; }
}
