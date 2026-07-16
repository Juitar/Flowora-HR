-- Physical cleanup for department-merge artifacts that were already logically deleted.
-- This migration deliberately targets only deleted departments and deleted department nodes.

CREATE TEMPORARY TABLE organization_deleted_department_cleanup AS
SELECT id
FROM department
WHERE is_deleted = 1;

CREATE TEMPORARY TABLE organization_deleted_node_cleanup AS
SELECT node.id
FROM organization_node node
JOIN organization_deleted_department_cleanup department ON department.id = node.business_id
WHERE node.node_type = 'DEPARTMENT'
  AND node.is_deleted = 1;

DELETE relation
FROM organization_node_relation relation
JOIN organization_deleted_node_cleanup node
  ON relation.child_node_id = node.id
  OR relation.parent_node_id = node.id;

DELETE node
FROM organization_node node
JOIN organization_deleted_node_cleanup deleted_node ON deleted_node.id = node.id;

DELETE department
FROM department department
JOIN organization_deleted_department_cleanup deleted_department ON deleted_department.id = department.id;

DROP TEMPORARY TABLE organization_deleted_node_cleanup;
DROP TEMPORARY TABLE organization_deleted_department_cleanup;
