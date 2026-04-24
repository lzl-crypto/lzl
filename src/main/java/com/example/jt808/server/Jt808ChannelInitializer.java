package com.example.jt808.server;

import com.example.jt808.codec.Jt808MessageDecoder;
import com.example.jt808.codec.Jt808MessageEncoder;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import org.springframework.stereotype.Component;

@Component
public class Jt808ChannelInitializer extends ChannelInitializer<SocketChannel> {
    private final Jt808ServerHandler serverHandler;

    public Jt808ChannelInitializer(Jt808ServerHandler serverHandler) {
        this.serverHandler = serverHandler;
    }

    @Override
    protected void initChannel(SocketChannel ch) {
        ch.pipeline()
                .addLast(new Jt808MessageDecoder())
                .addLast(new Jt808MessageEncoder())
                .addLast(serverHandler);
    }
}
