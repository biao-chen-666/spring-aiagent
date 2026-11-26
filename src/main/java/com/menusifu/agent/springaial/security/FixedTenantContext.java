package com.menusifu.agent.springaial.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 仅用于第一阶段的本地开发。生产环境必须提供基于认证信息的 TenantContext 实现。
 */
@Component
@Profile("!prod")
public class FixedTenantContext implements TenantContext {

    private final Long merchantId;

    public FixedTenantContext(@Value("${pos-agent.security.fixed-merchant-id}") Long merchantId) {
        this.merchantId = merchantId;
    }

    @Override
    public Long getCurrentMerchantId() {
        return merchantId;
    }
}
