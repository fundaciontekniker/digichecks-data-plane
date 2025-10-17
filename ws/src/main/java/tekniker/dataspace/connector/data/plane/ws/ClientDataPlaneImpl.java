package tekniker.dataspace.connector.data.plane.ws;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;

import dcat.model.DataAddress;
import dcat.model.Distribution;

import es.tekniker.http.model.HttpResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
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

@Path("/provider")
@Tag(name = "Data Plane Provider", description = "Data Plane Provider APIs")
@SecurityScheme(
	    name = "bearerAuth",
	    type = SecuritySchemeType.HTTP,
	    bearerFormat = "JWT",
	    scheme = "bearer"
)
public class ClientDataPlaneImpl {

	private static Logger log = LoggerFactory.getLogger(ClientDataPlaneImpl.class);
	
	DataPlaneHttpServer dphttps = null;
	DataPlaneMetadataManagerServer  dpmms = null;
	
	ObjectMapper mapper;
	
	String configfile = "tdc.properties";

	public ClientDataPlaneImpl() {
		
		try {
	        log.debug("Initializing 'ProviderDataPlaneImpl' Implementation'");    
	        
	        dphttps = new DataPlaneHttpServer();
	        dpmms = new DataPlaneMetadataManagerServer(configfile);
	        
	        mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);
	        
	        log.info("ProviderDataPlaneImpl OK");
	        
	    } catch (Exception e) {
	        log.error("An ERROR occured in 'ProviderDataPlaneImpl' Implementation': ",e);
	    }
		
	}
	
	
	@POST
	@Path("/{datasetid}")
	@Consumes(MediaType.APPLICATION_JSON)
	@Operation(summary = "POST Data to a Destination")
	@ApiResponses({
	    @ApiResponse(responseCode = "200", description = "Triggered" ),
	    @ApiResponse(responseCode = "400", description = "Bad Request" ),
	    @ApiResponse(responseCode = "500", description = "Internal Server Error")
	})
	public Response postData(@Parameter(description = "The id of the Dataset") @PathParam("datasetid") UUID datasetid,
			DataAddress to) {
	   	    
	    try {
	        
	        log.info("Post Data from Dataset with uuid "+datasetid+" to : " + mapper.writeValueAsString(to));
	        
	        //Get DataAddress from Dataset
	        log.info("Get DataAddress from Dataset");
	        DataAddress from = dpmms.getDataAddress(datasetid, "offered");
	        
	        if(from != null) {
	        	 log.info("OK. DataAddress: "+mapper.writeValueAsString(from));
	        	
	        	//Get Distribution from Dataset
	 	        log.info("Get Distribution from Dataset");
	        	Distribution distribution = dpmms.getDistribution(datasetid, "offered");
	        	
	        	if(distribution != null) {
		        	 log.info("OK. Distribution: "+mapper.writeValueAsString(distribution));
	        		
	        		//If HttpData Data Source
			        if(from.getEndpointtype().equalsIgnoreCase("HttpData")) {
			        	
			        	//Get HttpData
			        	HttpResponse response = dphttps.getHttpData(from, "", null);	
				        
				        if(response.getCode()==200) {
				        	
				        	log.info("OK");
					        
				        	//Validate correct Content-Type
				        	if(response.getHeaders().get("Content-Type").contains(distribution.getMediaType())) {
				        	
				        		//If HttpData Data Sink
					        	 if(to.getEndpointtype().equalsIgnoreCase("HttpData")) {
					        		
					        		 //Post HttpData
					        		 response = dphttps.postHttpData(to, response);
							        	
						        	 if(response.getCode()==200) {
						        	    log.info("OK");	
						 	        	return Response.ok().build();
						        	 }else {
						        		log.info("Unable to post data to destination");
							        	return Response.status(Status.INTERNAL_SERVER_ERROR).build();
						        	 }  
					        	 }else {
					 	        	log.error("Unknown Destination Endpoint Type: "+to.getEndpointtype());
					 	        	return Response.status(Status.BAD_REQUEST).build();
					        	 }
				        	}else{
				        		log.error("Dataset Distribution "+distribution.getMediaType()+" does not match received Content-Type "
				        				+ response.getHeaders().get("Content-Type"));
					        	return Response.status(Status.BAD_REQUEST).build();
				        	}			        	     
				        }else {
				        	log.error("Data can not be retrieved");
				        	return Response.status(response.getCode()).entity(response.getPayload()).build();
				        }	      
			        	
			        }else {
			        	log.error("Unknown Origin Endpoint Type: "+from.getEndpointtype());
			        	return Response.status(Status.BAD_REQUEST).build();
			        }
	        	}else {
		        	log.error("No Distribution found for Dataset with uuid : "+datasetid);
		        	return Response.status(Status.BAD_REQUEST).build();
		        }	        	
	        }else {
	        	log.error("No DataAddress found for Dataset with uuid : "+datasetid);
	        	return Response.status(Status.BAD_REQUEST).build();
	        }
	    } catch(Exception e) {
	        log.error("Error at postData: ", e);
	        return Response.status(Status.INTERNAL_SERVER_ERROR).entity(e.getMessage()).build();     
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
	@SecurityRequirement(name = "bearerAuth")
	public Response getDataWithoutAny(@Parameter(description = "The id of the Dataset") @PathParam("datasetid") UUID datasetid,
			@Context UriInfo uriInfo, @Context HttpHeaders headers) {
		return getData(datasetid, "", uriInfo, headers);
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
	@SecurityRequirement(name = "bearerAuth")
	public Response getData(@Parameter(description = "The id of the Dataset") @PathParam("datasetid") UUID datasetid,
			@PathParam("any") String any, @Context UriInfo uriInfo, @Context HttpHeaders headers) {
	   	    
	    try {
	        
	    	log.info("Get Data from Dataset with uuid "+datasetid);

			Map<String, List<String>> queryParams = new HashMap<>(uriInfo.getQueryParameters());
	        
    	 	if(headers.getRequestHeader("Authorization") != null) {
	        	
	        	String bearerToken = headers.getRequestHeader("Authorization").get(0).split("Bearer ")[1];
		        
	        	//Validate Authorization
	        	log.info("Validate Authorization: "+bearerToken);
	        	Jws<Claims> jwt = dphttps.validateJWT(bearerToken);
	        	
	        	if(jwt != null) {	 
		        	log.info("OK. JWT: "+jwt);

		        	//GET DataAddress from Dataset ID
	        		log.info("Get DataAddress from Dataset");
		 	        DataAddress from = dpmms.getDataAddress(datasetid, "offered");
		 	        
		 	        if(from != null) {
			        	 log.info("OK. DataAddress: "+mapper.writeValueAsString(from));
			        	
			        	//Get Distribution from Dataset ID
			 	        log.info("Get Distribution from Dataset");
			        	Distribution distribution = dpmms.getDistribution(datasetid, "offered");
			        	        	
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
						        	return Response.status(Status.INTERNAL_SERVER_ERROR).entity(new ErrorMessage("Data can not be retrieved")).build();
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
	        		log.error("No valid Authorization");
		        	return Response.status(Status.UNAUTHORIZED).entity(new ErrorMessage("No valid Authorization")).build();
	        	}        	
	        }else {
	        	log.error("No Authorization found");
	        	return Response.status(Status.UNAUTHORIZED).entity(new ErrorMessage("No Authorization found")).build();
	        }
	    } catch(Exception e) {
	        log.error("Error at getData: ", e);
	        return Response.status(Status.INTERNAL_SERVER_ERROR).entity(e.getMessage()).build();     
	    }       
	}   
	
}
