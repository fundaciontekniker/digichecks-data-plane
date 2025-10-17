package tekniker.dataspace.connector.data.plane.server;

import java.util.ArrayList;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dcat.model.DataAddress;
import dcat.model.DataSet;
import dcat.model.Distribution;

import com.fasterxml.jackson.core.type.TypeReference;

import es.tekniker.http.interactions.HttpInteractions;
import es.tekniker.http.model.HttpResponse;

import tekniker.dataspace.connector.commons.env.manager.MetadataManagerEnvironment;
import tekniker.dataspace.connector.commons.model.ResultSet;
import tekniker.dataspace.connector.commons.utils.ObjectMapperUtils;

public class DataPlaneMetadataManagerServer {

	private static Logger log = LoggerFactory.getLogger(DataPlaneMetadataManagerServer.class);
	
	
	public DataPlaneMetadataManagerServer(String configfile) {
		
		try{
			
			log.debug("Initializing 'DataPlaneMetadataManagerServer' Implementation'");  
	        
            log.debug("OK");
            
		}catch (Exception e) {
            log.error("An ERROR occured in 'DataPlaneMetadataManagerServer' Implementation': ",e);
        }
		
	}
	
	public String getDatasetType(UUID datasetid) throws Exception {
				
		try {
			
			DataSet dataset = getDataset(datasetid, "offered");
			
			if(dataset == null) {
				dataset = getDataset(datasetid, "requested");
				
				if(dataset != null)
					return "requested";
				else
						return null;
				
			}else
				return "offered";
						
		}catch(Exception e) {
			log.error("Error at getDatasetType: ", e);
			throw e;
		}
		
	}	
	
	public DataSet getDataset(UUID datasetid, String type) throws Exception {
		
		DataSet dataset = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);
			
			String path = MetadataManagerEnvironment.getPath()+"/datasets/"+type+"/"+datasetid;
			
			log.debug("Connecting to "+path+" (GET) ...");
			httpInteractions.setConnection(path, "GET");
			log.debug("OK");
				
			log.debug("Getting response...");		
			HttpResponse httpResponse = httpInteractions.getResponse();		
							
			if(httpResponse.getCode()!=200)
				log.warn("Unable to receive the Dataset. Code: "+httpResponse.getCode());
			else 
				dataset = ObjectMapperUtils.getMapper().readValue(httpResponse.getPayload().toString(), DataSet.class);	
			
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");	
			
			return dataset;
			
		}catch(Exception e) {
			log.error("Error at getDataset: ", e);
			throw e;
		}
		
	}
	
	//Get Data Address
	public DataAddress getDataAddress(UUID datasetid, String type) throws Exception {
		
		DataAddress dataAddress = null;
		
		try {
			
			UUID dataaddressid = getDataAddressByDataset(datasetid, type);
			
			if(dataaddressid != null)
				dataAddress = getDataAddressByID(dataaddressid);
			else
				log.error("No DataAddress found");
			
			return dataAddress;
			
		}catch(Exception e) {
			log.error("Error at getDataAddress: ", e);
			throw e;
		}
		
	}	
	
	public UUID getDataAddressByDataset(UUID datasetid, String type) throws Exception {
		
		UUID dataaddressid = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);
			
			String path = MetadataManagerEnvironment.getPath()+"/datasets/"+type+"/"+datasetid+"/dataaddress";
			
			log.debug("Connecting to "+path+" (GET) ...");
			httpInteractions.setConnection(path, "GET");
			log.debug("OK");
				
			log.debug("Getting response...");		
			HttpResponse httpResponse = httpInteractions.getResponse();		
							
			if(httpResponse.getCode()!=200)
				log.warn("Unable to receive the Data Address. Code: "+httpResponse.getCode());
			else 
				dataaddressid = ObjectMapperUtils.getMapper().readValue(httpResponse.getPayload().toString(), UUID.class);	
			
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");	
			
			return dataaddressid;
			
		}catch(Exception e) {
			log.error("Error at getDataAddressByDataset: ", e);
			throw e;
		}
		
	}
	
	public DataAddress getDataAddressByID(UUID dataaddresid) throws Exception {
		
		DataAddress dataAddress = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);

			String path = MetadataManagerEnvironment.getPath()+"/dataaddresses/"+dataaddresid;
			
			log.debug("Connecting to "+path+" (GET) ...");
			httpInteractions.setConnection(path, "GET");
			log.debug("OK");
				
			log.debug("Getting response...");		
			HttpResponse httpResponse = httpInteractions.getResponse();		
							
			if(httpResponse.getCode()!=200)
				log.error("Unable to receive the Data Address. Code: "+httpResponse.getCode());
			else 
				dataAddress = ObjectMapperUtils.getMapper().readValue(httpResponse.getPayload().toString(), DataAddress.class);	
			
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");	
			
			return dataAddress;
			
		}catch(Exception e) {
			log.error("Error at getDataAddressByID: ", e);
			throw e;
		}
		
	}
	
	//Get Distribution
	public Distribution getDistribution(UUID datasetid, String type) throws Exception {
		
		Distribution distribution = null;
		
		try {
			
			ArrayList<String> distributionsids = getDistributionByDataset(datasetid, type);
			
			if(distributionsids != null)
				distribution = getDistributionByID(distributionsids.get(0));
			else
				log.error("No Distribution found");
			
			return distribution;
			
		}catch(Exception e) {
			log.error("Error at getDistribution: ", e);
			throw e;
		}
		
	}
	
	public ArrayList<String> getDistributionByDataset(UUID datasetid, String type) throws Exception {
		
		ArrayList<String> distributionsids = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);
			
			String path = MetadataManagerEnvironment.getPath()+"/datasets/"+type+"/"+datasetid+"/distribution";
			
			log.debug("Connecting to "+path+" (GET) ...");
			httpInteractions.setConnection(path, "GET");
			log.debug("OK");
				 
			log.debug("Getting response...");		
			HttpResponse httpResponse = httpInteractions.getResponse();		
							
			if(httpResponse.getCode()!=200)
				log.warn("Unable to receive the Distributions. Code: "+httpResponse.getCode());
			else {
				Object data = ObjectMapperUtils.getMapper().readValue(httpResponse.getPayload().toString(), ResultSet.class).getData();
				distributionsids = ObjectMapperUtils.getMapper().convertValue(data, new TypeReference<ArrayList<String>>() {});
			}
			
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");	
			
			return distributionsids;
			
		}catch(Exception e) {
			log.error("Error at getDistributionByDataset: ", e);
			throw e;
		}
		
	}

	public Distribution getDistributionByID(String distributionid) throws Exception {
		
		Distribution distribution = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);
			
			String path = MetadataManagerEnvironment.getPath()+"/distribution/"+distributionid;
			
			log.debug("Connecting to "+path+" (GET) ...");
			httpInteractions.setConnection(path, "GET");
			log.debug("OK");
				
			log.debug("Getting response...");		
			HttpResponse httpResponse = httpInteractions.getResponse();		
							
			if(httpResponse.getCode()!=200)
				log.warn("Unable to receive the Distribution. Code: "+httpResponse.getCode());
			else 
				distribution = ObjectMapperUtils.getMapper().readValue(httpResponse.getPayload().toString(), Distribution.class);	
			
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");	
			
			return distribution;
			
		}catch(Exception e) {
			log.error("Error at getDistributionByID: ", e);
			throw e;
		}
		
	}
}
