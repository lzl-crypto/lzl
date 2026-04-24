package com.example.jt808.client;

import com.example.jt808.codec.Jt808MessageDecoder;
import com.example.jt808.codec.Jt808MessageEncoder;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Jt808DemoTerminalClient {
    private static final Logger log = LoggerFactory.getLogger(Jt808DemoTerminalClient.class);

    public static void main(String[] args) throws InterruptedException {
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 7611;
        String phone = args.length > 2 ? args[2] : "13912345678";

        EventLoopGroup group = new NioEventLoopGroup();
        try {
            Bootstrap bootstrap = new Bootstrap();
            bootstrap.group(group)
                    .channel(NioSocketChannel.class)
                    .handler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline()
                                    .addLast(new Jt808MessageDecoder())
                                    .addLast(new Jt808MessageEncoder())
                                    .addLast(new Jt808DemoTerminalHandler(phone));
                        }
                    });

            ChannelFuture future = bootstrap.connect(host, port).sync();
            log.info("demo terminal started, target={}:{} phone={}", host, port, phone);
            future.channel().closeFuture().sync();
        } finally {
            group.shutdownGracefully().sync();
            log.info("demo terminal stopped");
        }
    }
}
