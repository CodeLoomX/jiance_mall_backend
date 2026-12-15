package com.jiance.business.course.dto;

import java.io.IOException;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

/** 仅接受 JSON 整数，防止浮点数被静默截断。 */
public class StrictInteger extends JsonDeserializer<Integer>
{
    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException
    {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT))
            return context.reportInputMismatch(Integer.class,
                "priceFen".equals(parser.currentName()) ? "金额须为整数分" : "请使用整数");
        return parser.getIntValue();
    }
}
