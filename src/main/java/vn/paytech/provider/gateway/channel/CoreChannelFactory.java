package vn.paytech.provider.gateway.channel;

import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import vn.paytech.provider.gateway.utils.Utils;

@Component
public class CoreChannelFactory {
    private final ApplicationContext applicationContext;

    public CoreChannelFactory(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    public CoreChannel createCoreChannel(String channel) {
        return (CoreChannel) applicationContext.getBean(Utils.getBeanChannel(channel));
    }
}