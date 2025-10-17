package tekniker.dataspace.connector.data.plane.ws;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.cxf.jaxrs.ext.multipart.Attachment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.RequestPart;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;

import dcat.model.DataAddress;
import dcat.model.Distribution;
import es.tekniker.http.model.HttpResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.core.UriInfo;
import tekniker.dataspace.connector.commons.model.ErrorMessage;
import tekniker.dataspace.connector.data.plane.server.DataPlaneHttpServer;
import tekniker.dataspace.connector.data.plane.server.DataPlaneMetadataManagerServer;

@Path("/consumer")
@Tag(name = "Data Plane Consumer", description = "Data Plane Consumer APIs")
public class ServerDataPlaneImpl {

	private static Logger log = LoggerFactory.getLogger(ServerDataPlaneImpl.class);

	DataPlaneHttpServer dphttps = null;
	DataPlaneMetadataManagerServer dpmms = null;
	
	ObjectMapper mapper;
	
	String configfile = "tdc.properties";

	public ServerDataPlaneImpl() {
		
		try {
	        log.debug("Initializing 'ServerDataPlaneImpl' Implementation'");    

	        dphttps = new DataPlaneHttpServer();
	        dpmms = new DataPlaneMetadataManagerServer(configfile);
	        
	        mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);

	        log.info("Consumer DataPlaneImpl OK");	  
	        
	    } catch (Exception e) {
	        log.error("An ERROR occured in 'ServerDataPlaneImpl' Implementation': ",e);
	    }
		
	}
	
	@GET
	@Path("/{datasetid}")
	@Produces({MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML, MediaType.TEXT_PLAIN, "application/pdf", MediaType.APPLICATION_OCTET_STREAM})
	@Operation(summary = "GET Data from Origin")
	@ApiResponses({
	    @ApiResponse(responseCode = "200", description = "OK" ),
	    @ApiResponse(responseCode = "400", description = "Bad Request" ),
	    @ApiResponse(responseCode = "401", description = "Unauthorized" ),
	    @ApiResponse(responseCode = "404", description = "Not Found" ),
	    @ApiResponse(responseCode = "500", description = "Internal Server Error")
	})
	public Response getDataWithoutAny(@Parameter(description = "The id of the Dataset") @PathParam("datasetid") UUID datasetid, @Context UriInfo uriInfo) {
		return getData(datasetid, "", uriInfo);
	}
	
	@GET
	@Path("/{datasetid}/{any:.*}")
	@Produces({MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML, MediaType.TEXT_PLAIN, "application/pdf", MediaType.APPLICATION_OCTET_STREAM})
	@Operation(summary = "GET Data from Origin (Optional Parameters)")
	@ApiResponses({
	    @ApiResponse(responseCode = "200", description = "OK" ),
	    @ApiResponse(responseCode = "400", description = "Bad Request" ),
	    @ApiResponse(responseCode = "401", description = "Unauthorized" ),
	    @ApiResponse(responseCode = "404", description = "Not Found" ),
	    @ApiResponse(responseCode = "500", description = "Internal Server Error")
	})
	public Response getData(@Parameter(description = "The id of the Dataset") @PathParam("datasetid") UUID datasetid,
			@PathParam("any") String any, @Context UriInfo uriInfo) {
	   	    
	    try {
	        
	    	log.info("Get Data from Dataset with uuid "+datasetid);

			Map<String, List<String>> queryParams = new HashMap<>(uriInfo.getQueryParameters());
	                	
	    	//GET Dataset Type
	    	log.info("Get Dataset Type");
	    	String type = dpmms.getDatasetType(datasetid);
	    	
	    	if(type != null) {
		    		    	
	        	//GET DataAddress from Dataset ID
	        	log.info("Get DataAddress from Dataset");
	 	        DataAddress from = dpmms.getDataAddress(datasetid, type);
	 	        
	 	        if(from != null) {
		        	log.info("OK. DataAddress: "+mapper.writeValueAsString(from));	
	
		        	//Get Distribution from Dataset ID
		 	        log.info("Get Distribution from Dataset");
		        	Distribution distribution = dpmms.getDistribution(datasetid, type);
		        	
		        	if(distribution != null) {
			        	 log.info("OK. Distribution: "+mapper.writeValueAsString(distribution));
			        	 
			        	 //If HttpData Data Source
			        	 if(from.getEndpointtype().equalsIgnoreCase("HttpData")) {
					        	
					        	//Get HttpData
					        	HttpResponse response = dphttps.getHttpData(from, any, queryParams);	
					        	
					        	 if(response.getCode()==200) {
								        
							        	//Validate correct Content-Type
							        	if(response.getHeaders().get("Content-Type").contains(distribution.getMediaType())) {
							        		log.info("OK");
							        		return Response.status(response.getCode()).entity(response.getPayload()).header("Content-Type", distribution.getMediaType()).build();  
							        	}else{
							        		log.error("Dataset Distribution "+distribution.getMediaType()+" does not match received Content-Type "
							        				+ response.getHeaders().get("Content-Type"));
								        	return Response.status(Status.BAD_REQUEST).entity(new ErrorMessage("Dataset Distribution "+distribution.getMediaType()+" does not match received Content-Type "
							        				+ response.getHeaders().get("Content-Type"))).build();
							        	}			        	     
							        }else {
							        	log.error("Data can not be retrieved");
							        	return Response.status(response.getCode()).entity(response.getPayload()).build();
							        }	      
					        				        	
					        }else {
					        	log.error("Unknown Origin Endpoint Type: "+from.getEndpointtype());
					        	return Response.status(Status.BAD_REQUEST).entity(new ErrorMessage("Unknown Origin Endpoint Type: "+from.getEndpointtype())).build();
					        }	
			        	 
		        	}else {
			        	log.error("No Distribution found for Dataset with uuid : "+datasetid);
			        	return Response.status(Status.NOT_FOUND).entity(new ErrorMessage("No Distribution found for Dataset with uuid: "+datasetid)).build();
			        }
				}else {
					log.error("No DataAddress found for Dataset with uuid : "+datasetid);
					return Response.status(Status.NOT_FOUND).entity(new ErrorMessage("No DataAddress found for Dataset with uuid: "+datasetid)).build();
				}    	
	    	}else {
	    		log.error("No Dataset found with uuid : "+datasetid);
				return Response.status(Status.NOT_FOUND).type(MediaType.APPLICATION_JSON).entity(new ErrorMessage("No Dataset found with uuid: "+datasetid)).build();
	    	}
	    } catch(Exception e) {
	        log.error("Error at getData: ", e);
	        return Response.status(Status.INTERNAL_SERVER_ERROR).entity(e.getMessage()).build();     
	    }       
	}   
	
	@POST
    @Path("/upload/data")
	@Consumes({MediaType.APPLICATION_JSON, MediaType.APPLICATION_XML, MediaType.TEXT_PLAIN})
	@Produces({MediaType.APPLICATION_JSON})
	@Operation(summary = "Upload Data. Supported Media Types: application/json, application/xml, text/plain")
	@ApiResponses({
	    @ApiResponse(responseCode = "200", description = "Received" ),
	    @ApiResponse(responseCode = "415", description = "Unsupported Media Type"),
	    @ApiResponse(responseCode = "500", description = "Internal Server Error")
	})
	public Response getData(@Context HttpHeaders headers, InputStream inputStream) {
		
		try {
			
			log.info("Upload Data");
			
	        String contentType = headers.getHeaderString("Content-Type");
	        log.info("Content-Type: "+contentType);
	        
	        if (contentType.contains(MediaType.APPLICATION_JSON) || contentType.contains(MediaType.APPLICATION_XML)  ||
	        		contentType.contains(MediaType.TEXT_PLAIN)) {
	        	
	        	 String data = new String(inputStream.readAllBytes());
	             log.info("Data: " + data);
	             
	         	return Response.status(Status.OK).build();
                
            }else {
                return Response.status(Response.Status.UNSUPPORTED_MEDIA_TYPE).build();
            }
		
		}catch(Exception e) {
			log.error("Error at getData: ",e);
			return Response.status(Status.INTERNAL_SERVER_ERROR).entity(e.getMessage()).build();     	
		}  					
	}
	
	@POST
	@Path("/upload/file")
	@Consumes(MediaType.MULTIPART_FORM_DATA)
	@Produces({MediaType.APPLICATION_JSON})
	@Operation(summary = "Upload File. Supported Media Types: application/pdf")
	@ApiResponses({
	    @ApiResponse(responseCode = "200", description = "Received" ),
	    @ApiResponse(responseCode = "415", description = "Unsupported Media Type"),
	    @ApiResponse(responseCode = "500", description = "Internal Server Error")
	})
	public Response getFile(@RequestPart Attachment file) {
	   	    
	    try {    	
	    	
	    	log.info("Upload File");
	    	
	    	String contentType = file.getContentType().getType()+"/"+file.getContentType().getSubtype();
	        log.info("Content-Type: "+contentType);
	    	 
	    	if (contentType.contains("application/pdf")) { 
	    	
	    		log.info("Filename: "+file.getContentDisposition().getFilename());
		    		    	    
	         	return Response.status(Status.OK).build();
	    		
	    	}else {
                return Response.status(Response.Status.UNSUPPORTED_MEDIA_TYPE).build();
            }
	    		    			        	    		        
	    } catch(Exception e) {
	        log.error("Error at getFile: ", e);
	        return Response.status(Status.INTERNAL_SERVER_ERROR).entity(e.getMessage()).build();     
	    }       
	}   	
	
}
