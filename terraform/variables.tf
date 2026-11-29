variable "aws_region" {
  description = "AWS region for the GridPulse single-EC2 deployment"
  type        = string
  default     = "us-east-1"
}

variable "project_name" {
  description = "Project prefix for AWS resource naming"
  type        = string
  default     = "gridpulse-smartgrid"
}

variable "environment" {
  description = "Environment tag (dev, staging, prod)"
  type        = string
  default     = "dev"
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC"
  type        = string
  default     = "10.20.0.0/16"
}

variable "public_subnet_cidr" {
  description = "CIDR block for the public subnet hosting the EC2 instance"
  type        = string
  default     = "10.20.1.0/24"
}

variable "instance_type" {
  description = "On-Demand EC2 instance type (t3.medium = 2 vCPU, 4 GB RAM recommended for 6 JVMs + Postgres + Nginx)"
  type        = string
  default     = "t3.medium"
}

variable "root_volume_size_gb" {
  description = "Root EBS gp3 volume size in GB for OS, Docker images, and build cache"
  type        = number
  default     = 30
}

variable "pg_volume_size_gb" {
  description = "Dedicated persistent EBS gp3 volume size in GB for PostgreSQL data"
  type        = number
  default     = 20
}

variable "allowed_ssh_cidrs" {
  description = "CIDR blocks allowed to SSH (port 22). Leave empty to use AWS SSM Session Manager only."
  type        = list(string)
  default     = []
}

variable "allowed_admin_cidrs" {
  description = "Optional CIDR blocks allowed to access Eureka (:9000) and direct API Gateway (:8000) for debugging."
  type        = list(string)
  default     = []
}

variable "ssh_public_key" {
  description = "Optional SSH public key string to register an EC2 key pair (leave empty if using SSM or existing_key_name)"
  type        = string
  default     = ""
}

variable "existing_key_name" {
  description = "Optional name of an existing EC2 key pair in aws_region"
  type        = string
  default     = ""
}

variable "db_name" {
  description = "PostgreSQL database name"
  type        = string
  default     = "smartgrid"
}

variable "db_username" {
  description = "PostgreSQL username"
  type        = string
  default     = "postgres"
}

variable "db_password" {
  description = "PostgreSQL password"
  type        = string
  sensitive   = true
}

variable "jwt_secret" {
  description = "Shared HMAC JWT signing secret (minimum 32 characters)"
  type        = string
  sensitive   = true
}

variable "git_repo_url" {
  description = "Optional Git repository URL to auto-clone and launch Docker Compose on boot"
  type        = string
  default     = ""
}

variable "git_branch" {
  description = "Git branch to checkout when git_repo_url is set"
  type        = string
  default     = "main"
}
