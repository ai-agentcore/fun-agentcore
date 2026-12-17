package com.funagent.dto.converter;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;

public interface OutputConverter<Target extends OutputConverter<Target, Source>, Source> {

    @SuppressWarnings("unchecked")
    default Target convertFrom(Source source) {
        BeanUtil.copyProperties(source, this, configOptions());
        return (Target) this;
    }

    default CopyOptions configOptions() {
        return CopyOptions.create().ignoreNullValue().ignoreError();
    }
}
