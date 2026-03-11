package com.rim.tms.auth.service;

import java.util.Map;

import com.rim.tms.auth.model.ResourceModel;


public interface ResourceService {

	public Map<String , Object> createResource (ResourceModel resourceModel);
	
	public Map<String , Object> updateResource (ResourceModel resourceModel);
	
	public Map<String , Object> deleteResource (ResourceModel resourceModel);
	
	public Map<String , Object> getResourceByResourceId (ResourceModel resourceModel);
	
	public Map<String , Object> getAllResources ();
}
