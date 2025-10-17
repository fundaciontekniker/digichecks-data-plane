package tekniker.dataspace.connector.data.plane.ws;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import tekniker.dataspace.connector.commons.env.manager.MetadataManagerEnvironment;

public class DataPlaneStartupListener implements ServletContextListener{

    private static Logger log = LoggerFactory.getLogger(DataPlaneStartupListener.class);


    @Override
    public void contextInitialized(ServletContextEvent sce) {

       log.info("Metadata Manager Path initialized at startup: " + MetadataManagerEnvironment.getPath());
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {

    }
    
}
