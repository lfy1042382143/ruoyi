package com.ruoyi.ai.domain.vo;

/**
 * 提示词角色视图对象
 *
 * @author ruoyi-ai
 */
public class PromptRoleVo
{
    private String code;
    private String name;
    private String icon;
    private String description;

    public PromptRoleVo()
    {
    }

    public PromptRoleVo(String code, String name, String icon, String description)
    {
        this.code = code;
        this.name = name;
        this.icon = icon;
        this.description = description;
    }

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getIcon()
    {
        return icon;
    }

    public void setIcon(String icon)
    {
        this.icon = icon;
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }
}
