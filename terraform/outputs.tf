output "vpc_id" {
  description = "VPC ID"
  value       = aws_vpc.main.id
}

output "ec2_instance_id" {
  description = "On-Demand EC2 instance ID"
  value       = aws_instance.smartgrid.id
}

output "ec2_public_ip" {
  description = "Static Elastic IP of the SmartGrid EC2 host"
  value       = aws_eip.smartgrid.public_ip
}

output "frontend_url" {
  description = "Public URL for GridPulse SmartGrid UI (Nginx + /api reverse proxy)"
  value       = "http://${aws_eip.smartgrid.public_ip}"
}

output "postgres_ebs_volume_id" {
  description = "Dedicated persistent EBS volume ID for PostgreSQL storage"
  value       = aws_ebs_volume.postgres_data.id
}

output "ssm_connect_command" {
  description = "Connect via AWS Systems Manager Session Manager (no SSH port required)"
  value       = "aws ssm start-session --target ${aws_instance.smartgrid.id} --region ${var.aws_region}"
}
