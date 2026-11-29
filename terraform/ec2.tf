data "aws_ami" "ubuntu_24_04" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

resource "aws_key_pair" "deployer" {
  count      = var.ssh_public_key != "" ? 1 : 0
  key_name   = "${var.project_name}-${var.environment}-key"
  public_key = var.ssh_public_key
}

# IAM Role for AWS Systems Manager (SSM Session Manager — SSH-less secure shell)
data "aws_iam_policy_document" "ec2_assume_role" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ec2.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "ec2_ssm" {
  name               = "${var.project_name}-${var.environment}-ec2-role"
  assume_role_policy = data.aws_iam_policy_document.ec2_assume_role.json
}

resource "aws_iam_role_policy_attachment" "ssm_core" {
  role       = aws_iam_role.ec2_ssm.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_instance_profile" "ec2" {
  name = "${var.project_name}-${var.environment}-ec2-profile"
  role = aws_iam_role.ec2_ssm.name
}

# Dedicated Persistent EBS Volume for PostgreSQL Data
resource "aws_ebs_volume" "postgres_data" {
  availability_zone = aws_subnet.public.availability_zone
  size              = var.pg_volume_size_gb
  type              = "gp3"
  encrypted         = true

  tags = {
    Name = "${var.project_name}-${var.environment}-pgdata"
  }
}

# Static Elastic IP for the Single On-Demand EC2 Instance
resource "aws_eip" "smartgrid" {
  domain = "vpc"

  tags = {
    Name = "${var.project_name}-${var.environment}-eip"
  }
}

locals {
  resolved_key_name = var.ssh_public_key != "" ? aws_key_pair.deployer[0].key_name : (var.existing_key_name != "" ? var.existing_key_name : null)
}

resource "aws_instance" "smartgrid" {
  ami                    = data.aws_ami.ubuntu_24_04.id
  instance_type          = var.instance_type # On-Demand by default (no spot market options)
  subnet_id              = aws_subnet.public.id
  vpc_security_group_ids = [aws_security_group.smartgrid_ec2.id]
  iam_instance_profile   = aws_iam_instance_profile.ec2.name
  key_name               = local.resolved_key_name

  root_block_device {
    volume_size           = var.root_volume_size_gb
    volume_type           = "gp3"
    encrypted             = true
    delete_on_termination = true
  }

  metadata_options {
    http_tokens   = "required" # IMDSv2 enforced
    http_endpoint = "enabled"
  }

  user_data = templatefile("${path.module}/user_data.sh.tftpl", {
    pg_volume_id  = aws_ebs_volume.postgres_data.id
    public_ip     = aws_eip.smartgrid.public_ip
    db_name       = var.db_name
    db_username   = var.db_username
    db_password   = var.db_password
    jwt_secret    = var.jwt_secret
    git_repo_url  = var.git_repo_url
    git_branch    = var.git_branch
  })

  user_data_replace_on_change = false

  tags = {
    Name = "${var.project_name}-${var.environment}-host"
  }
}

resource "aws_volume_attachment" "postgres_data" {
  device_name = "/dev/sdf"
  volume_id   = aws_ebs_volume.postgres_data.id
  instance_id = aws_instance.smartgrid.id
}

resource "aws_eip_association" "smartgrid" {
  instance_id   = aws_instance.smartgrid.id
  allocation_id = aws_eip.smartgrid.id
}
