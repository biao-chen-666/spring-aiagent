package com.menusifu.chatbuddy.reply;

import com.menusifu.chatbuddy.reply.model.ReplyGeneration;
import com.menusifu.chatbuddy.web.dto.ReplyRequest;

public interface ReplyModelClient {

    ReplyGeneration generate(ReplyRequest request);
}
