import api from "./api";

// Add employee
export const addEmployee = async (empData, adminId, deptId) => {
  try {
    const response = await api.post(
      `/api/admin/addEmployee/${adminId}/${deptId}`,
      empData,
    );
    return response.data;
  } catch (error) {
    console.error("Error adding employee:", error);
    throw error;
  }
};

// Get all employees
export const getEpmloyees = async (id) => {
  try {
    const response = await api.get(`/api/admin/getEpmloyees/${id}`);
    return response.data;
  } catch (error) {
    console.error("Error getting employees:", error);
    throw error;
  }
};

// Delete employee
export const deleteEmployee = async (id) => {
  try {
    const response = await api.delete(`/api/admin/deleteEmployee/${id}`);
    return response.data;
  } catch (error) {
    console.error("Error deleting employee:", error);
    throw error;
  }
};

// Get admin profile
export const getAdminProfile = async (id) => {
  try {
    const response = await api.get(`/api/admin/getAdminProfile/${id}`);
    return response.data;
  } catch (error) {
    console.error("Error getting admin profile:", error);
    throw error;
  }
};

// Get one employee
export const getOneEmployee = async (id) => {
  try {
    const response = await api.get(`/api/admin/getOneEmployee/${id}`);
    return response.data;
  } catch (error) {
    console.error("Error getting employee:", error);
    throw error;
  }
};

// Update employee
export const updateEmployee = async (id, empData) => {
  try {
    const response = await api.put(`/api/admin/updateEmployee/${id}`, empData);
    return response.data;
  } catch (error) {
    console.error("Error updating employee:", error);
    throw error;
  }
};

// Update admin password
export const updateAdminPassword = async (adminEmail, passwordChangeData) => {
  try {
    const response = await api.patch(
      `/api/admin/updateAdminPassword/${adminEmail}`,
      passwordChangeData,
    );
    return response.data;
  } catch (error) {
    console.error("Error updating admin password:", error);
    throw error;
  }
};
